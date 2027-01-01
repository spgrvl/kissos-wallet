package com.spgrvl.kissos.categories.uncategorised

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.base.threading.DispatchersProvider
import com.spgrvl.kissos.base.time.TimeConverter
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.Expense
import com.spgrvl.kissos.data.model.TransactionId
import com.spgrvl.kissos.data.repository.AccountRepository
import com.spgrvl.kissos.data.repository.CategoryRepository
import com.spgrvl.kissos.domain.category.ShopExpenses
import com.spgrvl.kissos.domain.category.UncategorisedExpenses
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.wallet.domain.deprecated.logic.CategoryCreator
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateCategoryData
import com.spgrvl.kissos.ui.AppLanguage
import com.spgrvl.kissos.ui.ComposeViewModel
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.wallet.domain.action.global.StartDayOfMonthAct
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID
import javax.inject.Inject

@Immutable
data class UncategorisedExpensesState(
    val loading: Boolean,
    val shops: ImmutableList<ShopUi>,
    val categories: ImmutableList<CategoryUi>,
    /** Whether there are more from before the time shown. */
    val hasOlder: Boolean,
    /** What the user just did, to undo it. */
    val done: DoneUi?,
) {
    val count: Int = shops.sumOf { it.expenses.size }
}

/** The expenses with one name, or all the ones without a name. */
@Immutable
data class ShopUi(
    val name: String?,
    /** E.g. "12,80 €"; null when they're in different currencies. */
    val total: String?,
    val expenses: ImmutableList<ExpenseUi>,
)

@Immutable
@Suppress("DataClassTypedIDs")
data class ExpenseUi(
    val id: UUID,
    val name: String?,
    val money: String,
    /** E.g. "Card · 28 Dec 2026" */
    val details: String,
)

@Immutable
@Suppress("DataClassTypedIDs")
data class CategoryUi(val id: UUID, val name: String, val icon: String?)

@Immutable
data class DoneUi(
    val category: CategoryUi,
    val expenses: ImmutableList<UUID>,
    /** Whether the shop's next payments go there too. */
    val remembered: Boolean,
)

@Suppress("DataClassTypedIDs")
sealed interface UncategorisedExpensesEvent {
    data class Start(val from: Instant?, val to: Instant?) : UncategorisedExpensesEvent
    data object ShowOlder : UncategorisedExpensesEvent
    data class SetCategory(
        val expenses: ImmutableList<UUID>,
        val category: CategoryUi,
        val remember: Boolean,
    ) : UncategorisedExpensesEvent

    data object Undo : UncategorisedExpensesEvent
    data class NewCategory(val data: CreateCategoryData) : UncategorisedExpensesEvent
}

@Stable
@HiltViewModel
class UncategorisedExpensesViewModel @Inject constructor(
    @ApplicationContext
    private val context: Context,
    private val uncategorised: UncategorisedExpenses,
    private val categoryRepository: CategoryRepository,
    private val categoryCreator: CategoryCreator,
    private val accountRepository: AccountRepository,
    private val startDayOfMonth: StartDayOfMonthAct,
    private val timeProvider: TimeProvider,
    private val timeConverter: TimeConverter,
    private val dispatchers: DispatchersProvider,
) : ComposeViewModel<UncategorisedExpensesState, UncategorisedExpensesEvent>() {
    private var state by mutableStateOf(Loading)
    private var from: Instant? = null
    private var to: Instant? = null

    @Composable
    override fun uiState(): UncategorisedExpensesState = state

    override fun onEvent(event: UncategorisedExpensesEvent) {
        viewModelScope.launch {
            when (event) {
                is UncategorisedExpensesEvent.Start -> start(event)
                UncategorisedExpensesEvent.ShowOlder -> {
                    from = Instant.EPOCH
                    load(state.done)
                }

                is UncategorisedExpensesEvent.SetCategory -> {
                    val changed = uncategorised.setCategory(
                        ids = event.expenses.map(::TransactionId),
                        category = CategoryId(event.category.id),
                        remember = event.remember,
                    )
                    load(
                        DoneUi(
                            category = event.category,
                            expenses = changed.map { it.value }.toImmutableList(),
                            remembered = event.remember,
                        )
                    )
                }

                is UncategorisedExpensesEvent.NewCategory -> categoryCreator.createCategory(event.data) {
                    load(state.done)
                }

                UncategorisedExpensesEvent.Undo -> {
                    val done = state.done ?: return@launch
                    uncategorised.undo(
                        ids = done.expenses.map(::TransactionId),
                        category = CategoryId(done.category.id),
                        remembered = done.remembered,
                    )
                    load(done = null)
                }
            }
        }
    }

    private suspend fun start(event: UncategorisedExpensesEvent.Start) {
        state = Loading
        val month = TimePeriod.currentMonth(startDayOfMonth(Unit)).toRange(
            startDateOfMonth = startDayOfMonth(Unit),
            timeConverter = timeConverter,
            timeProvider = timeProvider,
        )
        from = event.from ?: month.from
        to = event.to ?: month.to
        load(done = null)
    }

    private suspend fun load(done: DoneUi?) {
        val from = from ?: Instant.EPOCH
        val to = to ?: timeProvider.utcNow()
        state = withContext(dispatchers.io) {
            val (shown, older) = uncategorised.find(Instant.EPOCH, to).partition { it.time >= from }
            val accounts = accountRepository.findAll().associate { it.id to it.name.value }
            UncategorisedExpensesState(
                loading = false,
                shops = UncategorisedExpenses.byShop(shown)
                    .map { shop -> toUi(shop) { accounts[it.account] } }
                    .toImmutableList(),
                categories = categoryRepository.findAll()
                    .map { CategoryUi(it.id.value, it.name.value, it.icon?.id) }
                    .toImmutableList(),
                hasOlder = older.isNotEmpty(),
                done = done?.takeIf { it.expenses.isNotEmpty() },
            )
        }
    }

    private fun toUi(shop: ShopExpenses, account: (Expense) -> String?): ShopUi {
        val texts = AppLanguage.localized(context)
        val currency = shop.expenses.map { it.value.asset.code }.distinct().singleOrNull()
        return ShopUi(
            name = shop.name,
            total = currency?.let { code ->
                CurrencyDisplay.money(texts, shop.expenses.sumOf { it.value.amount.value }, code)
            },
            expenses = shop.expenses.map {
                ExpenseUi(
                    id = it.id.value,
                    name = it.title?.value,
                    money = CurrencyDisplay.money(texts, it.value.amount.value, it.value.asset.code),
                    details = listOfNotNull(account(it), date(it.time)).joinToString(" · "),
                )
            }.toImmutableList(),
        )
    }

    private fun date(time: Instant): String = with(timeConverter) { time.toLocalDate() }
        .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

    private companion object {
        val Loading = UncategorisedExpensesState(
            loading = true,
            shops = persistentListOf(),
            categories = persistentListOf(),
            hasOlder = false,
            done = null,
        )
    }
}
