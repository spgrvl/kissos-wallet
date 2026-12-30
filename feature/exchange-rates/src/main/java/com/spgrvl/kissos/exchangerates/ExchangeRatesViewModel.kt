package com.spgrvl.kissos.exchangerates

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import arrow.core.raise.either
import com.spgrvl.kissos.base.Toaster
import com.spgrvl.kissos.base.threading.DispatchersProvider
import com.spgrvl.kissos.data.model.ExchangeRate
import com.spgrvl.kissos.data.model.primitive.AssetCode
import com.spgrvl.kissos.data.model.primitive.PositiveDouble
import com.spgrvl.kissos.data.repository.AccountRepository
import com.spgrvl.kissos.data.repository.CurrencyRepository
import com.spgrvl.kissos.data.repository.ExchangeRatesRepository
import com.spgrvl.kissos.domain.usecase.exchange.SyncExchangeRatesUseCase
import com.spgrvl.kissos.exchangerates.data.RateUi
import com.spgrvl.kissos.legacy.utils.countryCurrencyName
import com.spgrvl.kissos.ui.ComposeViewModel
import com.spgrvl.kissos.ui.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@Stable
@HiltViewModel
class ExchangeRatesViewModel @Inject constructor(
    private val syncExchangeRatesUseCase: SyncExchangeRatesUseCase,
    private val currencyRepo: CurrencyRepository,
    private val exchangeRatesRepo: ExchangeRatesRepository,
    private val accountRepository: AccountRepository,
    private val dispatchers: DispatchersProvider,
    private val toaster: Toaster,
) : ComposeViewModel<RatesState, RatesEvent>() {
    private var baseCurrency by mutableStateOf<AssetCode?>(null)
    private var usedCurrencies by mutableStateOf<Set<AssetCode>>(emptySet())

    @Composable
    override fun uiState(): RatesState {
        LaunchedEffect(Unit) {
            usedCurrencies = accountRepository.findAll().map { it.asset }.toSet()
            baseCurrency = currencyRepo.getBaseCurrency().also {
                viewModelScope.launch { syncExchangeRatesUseCase.sync(it) }
            }
        }
        val rates by remember { exchangeRatesRepo.findAll() }.collectAsState(initial = emptyList())
        return RatesState(
            baseCurrency = baseCurrency?.code.orEmpty(),
            rates = rates
                .filter { it.baseCurrency == baseCurrency && it.currency != baseCurrency }
                // Most people look for a country's currency
                .sortedBy { countryCurrencyName(it.currency.code, Locale.ENGLISH) == null }
                .map(::toUi)
                .toImmutableList(),
        )
    }

    private fun toUi(rate: ExchangeRate): RateUi = RateUi(
        currency = rate.currency.code,
        // They're saved the other way around
        value = 1 / rate.rate.value,
        isManual = rate.manualOverride,
        isUsed = rate.currency in usedCurrencies,
    )

    override fun onEvent(event: RatesEvent) {
        viewModelScope.launch(dispatchers.io) {
            when (event) {
                is RatesEvent.SetRate -> save(event.currency, event.value, isManual = true)
                is RatesEvent.UseAutomatic -> useAutomatic(event.currency)
            }
        }
    }

    private suspend fun save(currency: String, value: Double, isManual: Boolean) {
        val base = baseCurrency ?: return
        either {
            ExchangeRate(
                baseCurrency = base,
                currency = AssetCode.from(currency).bind(),
                rate = PositiveDouble.from(1 / value).bind(),
                manualOverride = isManual,
            )
        }
            .onRight { exchangeRatesRepo.save(it) }
            .onLeft { toaster.show(it) }
    }

    private suspend fun useAutomatic(currency: String) {
        val base = baseCurrency ?: return
        // Until the new one comes, or without internet, amounts still need a rate
        exchangeRatesRepo.findAll().first()
            .find { it.baseCurrency == base && it.currency.code == currency }
            ?.let { exchangeRatesRepo.save(it.copy(manualOverride = false)) }
        syncExchangeRatesUseCase.sync(base).onLeft { toaster.show(R.string.rates_no_internet) }
    }
}
