package com.spgrvl.kissos.merchants

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.model.Account
import com.spgrvl.kissos.data.model.AccountId
import com.spgrvl.kissos.data.model.Afm
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.Merchant
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.data.repository.AccountRepository
import com.spgrvl.kissos.data.repository.CategoryRepository
import com.spgrvl.kissos.data.repository.MerchantRepository
import com.spgrvl.kissos.ui.ComposeViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class MerchantsState(
    val merchants: ImmutableList<MerchantUi>,
    val categories: ImmutableList<Category>,
    val accounts: ImmutableList<Account>,
    val isLoaded: Boolean,
)

@Immutable
data class MerchantUi(
    val afm: String,
    val displayName: String,
    val category: CategoryId?,
    val account: AccountId?,
)

sealed interface MerchantsEvent {
    data class Save(
        val afm: String,
        val displayName: String,
        val category: CategoryId?,
        val account: AccountId?,
    ) : MerchantsEvent

    data class Delete(val afm: String) : MerchantsEvent
}

@Stable
@HiltViewModel
class MerchantsViewModel @Inject constructor(
    private val merchantRepository: MerchantRepository,
    private val categoryRepository: CategoryRepository,
    private val accountRepository: AccountRepository,
    private val timeProvider: TimeProvider,
) : ComposeViewModel<MerchantsState, MerchantsEvent>() {
    private var merchants by mutableStateOf<List<Merchant>?>(null)
    private var categories by mutableStateOf<List<Category>>(emptyList())
    private var accounts by mutableStateOf<List<Account>>(emptyList())

    @Composable
    override fun uiState(): MerchantsState {
        LaunchedEffect(Unit) {
            categories = categoryRepository.findAll()
            accounts = accountRepository.findAll()
            merchants = merchantRepository.findAll()
        }

        return MerchantsState(
            merchants = merchants.orEmpty().map(::toUi).toImmutableList(),
            categories = categories.toImmutableList(),
            accounts = accounts.toImmutableList(),
            isLoaded = merchants != null,
        )
    }

    // What was deleted since is left out
    private fun toUi(merchant: Merchant): MerchantUi = MerchantUi(
        afm = merchant.afm.value,
        displayName = merchant.displayName.value,
        category = merchant.defaultCategory?.takeIf { id -> categories.any { it.id == id } },
        account = merchant.defaultAccount?.takeIf { id -> accounts.any { it.id == id } },
    )

    override fun onEvent(event: MerchantsEvent) {
        viewModelScope.launch {
            when (event) {
                is MerchantsEvent.Save -> save(event)
                is MerchantsEvent.Delete -> Afm.from(event.afm).onRight { merchantRepository.deleteByAfm(it) }
            }
            merchants = merchantRepository.findAll()
        }
    }

    private suspend fun save(event: MerchantsEvent.Save) {
        val afm = Afm.from(event.afm).getOrNull() ?: return
        val displayName = NotBlankTrimmedString.from(event.displayName).getOrNull() ?: return
        merchantRepository.save(
            Merchant(
                afm = afm,
                displayName = displayName,
                defaultCategory = event.category,
                defaultAccount = event.account,
                updatedAt = timeProvider.utcNow(),
            )
        )
    }
}
