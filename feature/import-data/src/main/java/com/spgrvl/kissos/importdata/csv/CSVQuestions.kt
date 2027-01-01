package com.spgrvl.kissos.importdata.csv

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.importdata.csv.domain.DateOrder
import com.spgrvl.kissos.importdata.csv.domain.TypeFrom
import com.spgrvl.kissos.importdata.csv.domain.parseDate
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceCard
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceDialog
import com.spgrvl.kissos.wallet.ui.theme.components.DetailRow
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.rememberChoiceDetails
import com.spgrvl.kissos.wallet.ui.theme.components.typeLook
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import java.time.format.DateTimeFormatter

private val Questions = listOf(CSVStep.Amount, CSVStep.Type, CSVStep.Date, CSVStep.Account, CSVStep.Optional)

/** One question, with how many are left above it. */
@Composable
internal fun QuestionPage(
    @StringRes title: Int,
    @StringRes text: Int,
    state: CSVState,
    onNext: () -> Unit,
    @StringRes button: Int = R.string.next,
    content: LazyListScope.() -> Unit,
) {
    val nav = navigation()
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        // A list of its own for each, so the next one doesn't open scrolled down
        key(state.step) {
            LazyColumn(Modifier.weight(1f).testTag("csv_question")) {
                item { PageTitle(stringResource(title)) }
                item { Progress(step = Questions.indexOf(state.step) + 1) }
                item { PageText(stringResource(text), Modifier.padding(bottom = 12.dp)) }
                content()
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
        MainButton(
            text = stringResource(button),
            enabled = state.canContinue,
            onClick = onNext,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("csv_next"),
        )
    }
}

@Composable
private fun Progress(step: Int) {
    val description = stringResource(R.string.csv_step, step, Questions.size)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Questions.indices.forEach {
            val color = if (it < step) UI.colors.primary else UI.colors.medium
            Box(Modifier.weight(1f).height(6.dp).background(color, CircleShape))
        }
    }
}

private fun LazyListScope.choice(content: @Composable () -> Unit) {
    item {
        Box(Modifier.padding(horizontal = 20.dp, vertical = 5.dp)) { content() }
    }
}

private fun LazyListScope.columns(state: CSVState, selected: Int?, onPick: (Int) -> Unit) {
    state.columns.forEach { column ->
        choice {
            ChoiceCard(
                title = column.name,
                description = column.samples,
                selected = column.index == selected,
                onClick = { onPick(column.index) },
            )
        }
    }
}

@Composable
internal fun AmountPage(state: CSVState, onEvent: (CSVEvent) -> Unit) {
    QuestionPage(
        title = R.string.csv_question_amount,
        text = R.string.csv_question_amount_description,
        state = state,
        onNext = { onEvent(CSVEvent.Next) },
    ) {
        columns(state, selected = state.fields.amount) {
            onEvent(CSVEvent.SetFields(state.fields.copy(amount = it)))
        }
    }
}

@Composable
internal fun TypePage(state: CSVState, onEvent: (CSVEvent) -> Unit) {
    val fields = state.fields
    var picking by remember { mutableStateOf<String?>(null) }
    val pickFrom = { from: TypeFrom -> onEvent(CSVEvent.SetFields(fields.copy(typeFrom = from))) }
    QuestionPage(
        title = R.string.csv_question_type,
        text = R.string.csv_question_type_description,
        state = state,
        onNext = { onEvent(CSVEvent.Next) },
    ) {
        if (state.hasNegative) {
            choice {
                ChoiceCard(
                    title = stringResource(R.string.csv_type_sign),
                    description = stringResource(R.string.csv_type_sign_description),
                    selected = fields.typeFrom == TypeFrom.Sign,
                    onClick = { pickFrom(TypeFrom.Sign) },
                )
            }
        } else {
            choice {
                ChoiceCard(
                    title = stringResource(R.string.csv_type_expenses),
                    description = stringResource(R.string.csv_type_expenses_description),
                    selected = fields.typeFrom == TypeFrom.AllExpenses,
                    onClick = { pickFrom(TypeFrom.AllExpenses) },
                )
            }
        }
        item { MenuSection(stringResource(R.string.csv_type_column)) }
        columns(state, selected = fields.type.takeIf { fields.typeFrom == TypeFrom.Column }) {
            onEvent(
                CSVEvent.SetFields(fields.copy(typeFrom = TypeFrom.Column, type = it, typeWords = emptyMap()))
            )
        }
        if (state.types.isNotEmpty()) {
            item { MenuSection(stringResource(R.string.csv_type_words)) }
            items(state.types) { (word, type) ->
                DetailRow(
                    icon = R.drawable.ic_vue_money_transfer,
                    label = word,
                    value = type?.let { stringResource(nameOf(it)) },
                    empty = stringResource(R.string.csv_type_unknown),
                    onClick = { picking = word },
                )
            }
        }
    }
    picking?.let { word ->
        ChoiceDialog(
            title = word,
            options = persistentListOf(TransactionType.EXPENSE, TransactionType.INCOME, TransactionType.TRANSFER),
            selected = state.types.find { it.first == word }?.second,
            name = { type -> type?.let { stringResource(nameOf(it)) }.orEmpty() },
            look = { type -> type?.let { typeLook(it) } },
            onDismiss = { picking = null },
            onPick = { type ->
                if (type != null) {
                    onEvent(CSVEvent.SetFields(fields.copy(typeWords = fields.typeWords + (word to type))))
                }
                picking = null
            },
        )
    }
}

@StringRes
private fun nameOf(type: TransactionType): Int = when (type) {
    TransactionType.EXPENSE -> R.string.expense
    TransactionType.INCOME -> R.string.csv_income
    TransactionType.TRANSFER -> R.string.transfer
}

@Composable
internal fun DatePage(state: CSVState, onEvent: (CSVEvent) -> Unit) {
    val fields = state.fields
    val unclear = state.unclearDate
    val locale = LocalConfiguration.current.locales[0]
    QuestionPage(
        title = R.string.csv_question_date,
        text = R.string.csv_question_date_description,
        state = state,
        onNext = { onEvent(CSVEvent.Next) },
    ) {
        columns(state, selected = fields.date) { onEvent(CSVEvent.PickDate(it)) }
        if (unclear != null) {
            item { MenuSection(stringResource(R.string.csv_date_is, unclear.substringBefore(' '))) }
            DateOrder.entries.forEach { order ->
                choice {
                    ChoiceCard(
                        title = parseDate(unclear, order)
                            ?.format(DateTimeFormatter.ofPattern("d MMMM", locale)).orEmpty(),
                        description = stringResource(
                            if (order == DateOrder.DayFirst) R.string.csv_date_day else R.string.csv_date_month
                        ),
                        selected = fields.dateOrder == order,
                        onClick = { onEvent(CSVEvent.SetFields(fields.copy(dateOrder = order))) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun AccountPage(state: CSVState, onEvent: (CSVEvent) -> Unit) {
    val fields = state.fields
    var picking by remember { mutableStateOf(false) }
    QuestionPage(
        title = R.string.csv_question_account,
        text = R.string.csv_question_account_description,
        state = state,
        onNext = { onEvent(CSVEvent.Next) },
    ) {
        columns(state, selected = fields.account.takeIf { fields.singleAccount == null }) {
            onEvent(CSVEvent.SetFields(fields.copy(account = it, singleAccount = null)))
        }
        if (state.accounts.isNotEmpty()) {
            item { MenuSection(stringResource(R.string.csv_account_none)) }
            choice {
                ChoiceCard(
                    title = state.accounts.find { it.id.value == fields.singleAccount }?.name?.value
                        ?: stringResource(R.string.pick_an_account),
                    description = stringResource(R.string.csv_account_one),
                    selected = fields.singleAccount != null,
                    onClick = { picking = true },
                )
            }
        }
    }
    if (picking) {
        val details = rememberChoiceDetails()
        ChoiceDialog(
            title = stringResource(R.string.which_account),
            options = state.accounts.toImmutableList(),
            selected = state.accounts.find { it.id.value == fields.singleAccount },
            name = { it?.name?.value.orEmpty() },
            look = { details.account(it?.id?.value) },
            onDismiss = { picking = false },
            onPick = {
                onEvent(CSVEvent.SetFields(fields.copy(singleAccount = it?.id?.value)))
                picking = false
            },
        )
    }
}
