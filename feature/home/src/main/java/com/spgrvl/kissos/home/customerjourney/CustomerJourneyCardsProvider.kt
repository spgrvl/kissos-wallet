package com.spgrvl.kissos.home.customerjourney

import android.content.Context
import android.content.pm.PackageManager
import com.spgrvl.kissos.base.legacy.SharedPrefs
import com.spgrvl.kissos.base.legacy.stringRes
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.base.time.TimeConverter
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.db.dao.read.PlannedPaymentRuleDao
import com.spgrvl.kissos.data.db.dao.write.BankNotificationDao
import com.spgrvl.kissos.data.db.entity.DetectedPaymentStatus
import com.spgrvl.kissos.data.repository.TransactionRepository
import com.spgrvl.kissos.design.l0_system.Gradient
import com.spgrvl.kissos.design.l0_system.Green
import com.spgrvl.kissos.design.l0_system.GreenLight
import com.spgrvl.kissos.design.l0_system.Kissos
import com.spgrvl.kissos.design.l0_system.Orange
import com.spgrvl.kissos.design.l0_system.Purple
import com.spgrvl.kissos.design.l0_system.Red
import com.spgrvl.kissos.domain.banknotification.BankNotificationPrefs
import com.spgrvl.kissos.domain.banknotification.SupportedBankApps
import com.spgrvl.kissos.domain.category.UncategorisedExpenses
import com.spgrvl.kissos.legacy.KissosWalletCtx
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.navigation.AccountsScreen
import com.spgrvl.kissos.navigation.BankNotificationsScreen
import com.spgrvl.kissos.navigation.DetectedPaymentsScreen
import com.spgrvl.kissos.navigation.EditPlannedScreen
import com.spgrvl.kissos.navigation.PieChartStatisticScreen
import com.spgrvl.kissos.navigation.UncategorisedExpensesScreen
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.widget.transaction.AddTransactionWidgetCompact
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject

@Deprecated("Legacy code")
class CustomerJourneyCardsProvider @Inject constructor(
  private val transactionRepository: TransactionRepository,
  private val plannedPaymentRuleDao: PlannedPaymentRuleDao,
  private val sharedPrefs: SharedPrefs,
  private val kissosContext: KissosWalletCtx,
  private val timeProvider: TimeProvider,
  private val bankNotificationDao: BankNotificationDao,
  private val bankNotificationPrefs: BankNotificationPrefs,
  private val uncategorisedExpenses: UncategorisedExpenses,
  private val timeConverter: TimeConverter,
  @ApplicationContext
  private val context: Context,
) {

  suspend fun loadCards(): List<CustomerJourneyCardModel> {
    val trnCount = transactionRepository.countHappenedTransactions().value
    val plannedPaymentsCount = plannedPaymentRuleDao.countPlannedPayments()
    val deps = CustomerJourneyDeps(
      timeProvider = timeProvider,
    )

    val waitingPayments = bankNotificationDao.countPayments(DetectedPaymentStatus.NEW)
    val (adjustBalance, others) = activeCards()
      .filter {
        it.condition(
          trnCount,
          plannedPaymentsCount,
          kissosContext,
          deps
        ) && !isCardDismissed(it)
      }
      .partition { it.id == ADJUST_BALANCE_ID }
    return listOfNotNull(detectedPaymentsCard(waitingPayments)) +
      adjustBalance +
      listOfNotNull(bankNotificationsSetupCard()?.takeUnless(::isCardDismissed)) +
      listOfNotNull(uncategorisedCard()?.takeUnless(::isCardDismissed)) +
      others
  }

  /** Suggests reading bank notifications to people with a supported bank app, until they turn it on. */
  private suspend fun bankNotificationsSetupCard(): CustomerJourneyCardModel? {
    val apps = if (bankNotificationPrefs.enabled.first()) {
      emptyList()
    } else {
      SupportedBankApps.installed(context).map(::appLabel)
    }
    return CustomerJourneyCardModel(
      id = "bank_notifications_setup",
      condition = { _, _, _, _ -> true },
      title = stringRes(R.string.bank_notifications_setup_title),
      description = stringRes(R.string.bank_notifications_setup_description, apps.joinToString(", ")),
      cta = stringRes(R.string.bank_notifications_setup),
      ctaIcon = R.drawable.ic_custom_bank_s,
      background = Gradient.solid(Purple),
      hasDismiss = true,
      onAction = { navigation, _, _ ->
        navigation.navigateTo(BankNotificationsScreen)
      }
    ).takeIf { apps.isNotEmpty() }
  }

  /** Suggests putting this month's expenses in categories, once there are a few. Dismissing it is for the month. */
  private suspend fun uncategorisedCard(): CustomerJourneyCardModel? {
    val startDay = kissosContext.startDayOfMonth
    val month = TimePeriod.currentMonth(startDay).toRange(startDay, timeConverter, timeProvider)
    val expenses = uncategorisedExpenses.find(month.from(), month.to())
    return CustomerJourneyCardModel(
      id = "uncategorised_expenses_${month.from().epochSecond}",
      condition = { _, _, _, _ -> true },
      title = stringRes(R.string.uncategorised_card_title, expenses.size.toString()),
      description = stringRes(R.string.uncategorised_card_description),
      cta = stringRes(R.string.set_categories),
      ctaIcon = R.drawable.ic_custom_category_s,
      background = Gradient.solid(Purple),
      hasDismiss = true,
      onAction = { navigation, _, _ ->
        navigation.navigateTo(UncategorisedExpensesScreen())
      }
    ).takeIf { expenses.size >= UNCATEGORISED_FROM }
  }

  private fun appLabel(packageName: String): String = try {
    val packageManager = context.packageManager
    packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString()
  } catch (e: PackageManager.NameNotFoundException) {
    packageName
  }

  private fun isCardDismissed(cardData: CustomerJourneyCardModel): Boolean {
    return sharedPrefs.getBoolean(sharedPrefsKey(cardData), false)
  }

  fun dismissCard(cardData: CustomerJourneyCardModel) {
    sharedPrefs.putBoolean(sharedPrefsKey(cardData), true)
  }

  private fun sharedPrefsKey(cardData: CustomerJourneyCardModel): String {
    return "${cardData.id}${SharedPrefs._CARD_DISMISSED}"
  }

  companion object {
    /** Fewer than this aren't worth a card. */
    private const val UNCATEGORISED_FROM = 5

    /** Payments from bank notifications waiting for the user; it goes away once there are none. */
    private fun detectedPaymentsCard(waiting: Long): CustomerJourneyCardModel? = waiting.takeIf { it > 0 }?.let {
      CustomerJourneyCardModel(
        id = "detected_payments",
        condition = { _, _, _, _ -> true },
        title = stringRes(R.string.detected_payments),
        description = stringRes(R.string.detected_payments_waiting, it.toString()),
        cta = stringRes(R.string.detected_payments_review),
        ctaIcon = R.drawable.ic_notification_m,
        background = Gradient.solid(Kissos),
        hasDismiss = false,
        onAction = { navigation, _, _ ->
          navigation.navigateTo(DetectedPaymentsScreen)
        }
      )
    }

    // A function, not a value: the texts must follow the app's current language
    fun activeCards(): List<CustomerJourneyCardModel> = listOf(
      adjustBalanceCard(),
      addPlannedPaymentCard(),
      didYouKnow_pinAddTransactionWidgetCard(),
      didYouKnow_expensesPieChart(),
    )

    private const val ADJUST_BALANCE_ID = "adjust_balance"

    fun adjustBalanceCard() = CustomerJourneyCardModel(
      id = ADJUST_BALANCE_ID,
      condition = { trnCount, _, _, _ ->
        trnCount == 0L
      },
      title = stringRes(R.string.adjust_initial_balance),
      description = stringRes(R.string.adjust_initial_balance_description),
      cta = stringRes(R.string.to_accounts),
      ctaIcon = R.drawable.ic_custom_account_s,
      background = Gradient.solid(Kissos),
      hasDismiss = false,
      onAction = { navigation, _, _ ->
        navigation.navigateTo(AccountsScreen)
      }
    )

    fun addPlannedPaymentCard() = CustomerJourneyCardModel(
      id = "add_planned_payment",
      condition = { trnCount, plannedPaymentCount, _, _ ->
        trnCount >= 1 && plannedPaymentCount == 0L
      },
      title = stringRes(R.string.create_first_planned_payment),
      description = stringRes(R.string.create_first_planned_payment_description),
      cta = stringRes(R.string.add_planned_payment),
      ctaIcon = R.drawable.ic_planned_payments,
      background = Gradient.solid(Orange),
      hasDismiss = true,
      onAction = { navigation, _, _ ->
        navigation.navigateTo(
          EditPlannedScreen(
            type = TransactionType.EXPENSE,
            plannedPaymentRuleId = null,
            typeChosen = false
          )
        )
      }
    )

    fun didYouKnow_pinAddTransactionWidgetCard() = CustomerJourneyCardModel(
      id = "add_transaction_widget",
      condition = { trnCount, _, _, _ ->
        trnCount >= 3
      },
      title = stringRes(R.string.did_you_know),
      description = stringRes(R.string.widget_description),
      cta = stringRes(R.string.add_widget),
      ctaIcon = R.drawable.ic_custom_atom_s,
      background = Gradient.solid(GreenLight),
      hasDismiss = true,
      onAction = { _, _, kissosActivity ->
        kissosActivity.pinWidget(AddTransactionWidgetCompact::class.java)
      }
    )

    fun didYouKnow_expensesPieChart() = CustomerJourneyCardModel(
      id = "expenses_pie_chart",
      condition = { trnCount, _, _, _ ->
        trnCount >= 7
      },
      title = stringRes(R.string.did_you_know),
      description = stringRes(R.string.you_can_see_a_piechart),
      cta = stringRes(R.string.expenses_piechart),
      ctaIcon = R.drawable.ic_custom_bills_s,
      background = Gradient.solid(Red),
      hasDismiss = true,
      onAction = { navigation, _, _ ->
        navigation.navigateTo(PieChartStatisticScreen(type = TransactionType.EXPENSE))
      }
    )

    fun rateUsCard() = CustomerJourneyCardModel(
      id = "rate_us",
      condition = { trnCount, _, _, _ ->
        trnCount >= 10
      },
      title = stringRes(R.string.review_kissos),
      description = stringRes(R.string.review_kissos_description),
      cta = stringRes(R.string.rate_us_on_google_play),
      ctaIcon = R.drawable.ic_custom_star_s,
      background = Gradient.solid(Green),
      hasDismiss = true,
      onAction = { _, _, kissosActivity ->
        kissosActivity.reviewKissosWallet(dismissReviewCard = true)
      }
    )
  }
}
