package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spgrvl.kissos.data.repository.AccountRepository
import com.spgrvl.kissos.data.repository.CategoryRepository
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.action.account.CalcAccBalanceAct
import com.spgrvl.kissos.wallet.domain.action.viewmodel.home.ShouldHideBalanceAct
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** The icons and colors of accounts and categories, and the money in each account, by their ids. */
@Immutable
class ChoiceDetails(
    private val accounts: Map<UUID, AccountDetails> = emptyMap(),
    private val categories: Map<UUID, ChoiceLook> = emptyMap(),
) {
    @Composable
    fun account(id: UUID?): ChoiceLook {
        val account = id?.let(accounts::get)
        val context = LocalContext.current
        return ChoiceLook(
            defaultIcon = R.drawable.ic_vue_money_wallet,
            iconName = account?.icon,
            value = account?.balance?.let { CurrencyDisplay.money(context, it, account.currency) },
        )
    }

    fun category(id: UUID?): ChoiceLook =
        id?.let(categories::get) ?: ChoiceLook(defaultIcon = R.drawable.ic_vue_money_tag)
}

/** @param balance null when the amounts are hidden */
@Immutable
class AccountDetails(val icon: String?, val currency: String, val balance: Double?)

/** So that every list can show them, without each page having to know them. */
@HiltViewModel
class ChoiceDetailsViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val calcAccBalanceAct: CalcAccBalanceAct,
    private val shouldHideBalanceAct: ShouldHideBalanceAct,
) : ViewModel() {
    var details by mutableStateOf(ChoiceDetails())
        private set

    fun load() {
        viewModelScope.launch {
            val hideAmounts = shouldHideBalanceAct(Unit)
            details = ChoiceDetails(
                accounts = accountRepository.findAll().associate { account ->
                    account.id.value to AccountDetails(
                        icon = account.icon?.id,
                        currency = account.asset.code,
                        balance = if (hideAmounts) {
                            null
                        } else {
                            calcAccBalanceAct(CalcAccBalanceAct.Input(account)).balance.toDouble()
                        },
                    )
                },
                categories = categoryRepository.findAll().associate { category ->
                    category.id.value to ChoiceLook(
                        defaultIcon = R.drawable.ic_vue_money_tag,
                        iconName = category.icon?.id,
                        color = Color(category.color.value),
                    )
                },
            )
        }
    }
}

@Composable
fun rememberChoiceDetails(): ChoiceDetails {
    // Previews have no data
    if (LocalInspectionMode.current || LocalViewModelStoreOwner.current == null) return ChoiceDetails()
    val viewModel: ChoiceDetailsViewModel = viewModel()
    LaunchedEffect(viewModel) { viewModel.load() }
    return viewModel.details
}
