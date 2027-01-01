package com.spgrvl.kissos.importdata.csv

import com.spgrvl.kissos.importdata.csv.domain.CSVRow
import com.spgrvl.kissos.importdata.csv.domain.CsvFields
import com.spgrvl.kissos.importdata.csv.domain.TypeFrom
import com.spgrvl.kissos.importdata.csv.domain.dateOrder
import com.spgrvl.kissos.importdata.csv.domain.guessType
import com.spgrvl.kissos.importdata.csv.domain.isNegative
import com.spgrvl.kissos.importdata.csv.domain.parseAmount
import com.spgrvl.kissos.importdata.csv.domain.parseDate
import com.spgrvl.kissos.importdata.csv.domain.unclearDate
import com.spgrvl.kissos.importdata.csv.domain.values
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

private const val Samples = 3
private const val MostTypes = 12

internal fun csvColumns(names: List<String>, rows: List<CSVRow>): ImmutableList<CsvColumn> =
    names.mapIndexed { index, name ->
        CsvColumn(
            index = index,
            name = name.ifEmpty { "${index + 1}" },
            samples = rows.asSequence().map { it.value(index) }.filter { it.isNotEmpty() }.distinct()
                .take(Samples).joinToString(),
        )
    }.toImmutableList()

/** What's known about the chosen columns, for the page of [step]. */
internal fun csvState(step: CSVStep, rows: List<CSVRow>, fields: CsvFields): CSVState {
    val types = if (step == CSVStep.Type && fields.typeFrom == TypeFrom.Column) {
        rows.values(fields.type).distinct().take(MostTypes).map { it to (fields.typeWords[it] ?: guessType(it)) }
    } else {
        emptyList()
    }
    val dates = if (step == CSVStep.Date) rows.values(fields.date) else emptyList()
    return CSVState(
        step = step,
        fields = fields,
        hasNegative = step == CSVStep.Type && rows.values(fields.amount).any(::isNegative),
        types = types.toImmutableList(),
        unclearDate = if (dateOrder(dates) == null) unclearDate(dates) else null,
        canContinue = when (step) {
            CSVStep.Amount -> rows.values(fields.amount).any { parseAmount(it) != null }
            CSVStep.Type -> fields.typeFrom != TypeFrom.Column || types.any { it.second != null }
            CSVStep.Date -> dates.any { parseDate(it, fields.dateOrder) != null }
            CSVStep.Account -> fields.singleAccount != null || rows.values(fields.account).isNotEmpty()
            else -> true
        },
    )
}
