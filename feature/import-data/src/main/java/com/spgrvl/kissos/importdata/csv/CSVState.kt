package com.spgrvl.kissos.importdata.csv

import androidx.compose.runtime.Immutable
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.data.backup.ImportResult
import com.spgrvl.kissos.data.model.Account
import com.spgrvl.kissos.importdata.csv.domain.CsvFields
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Suppress("DataClassDefaultValues")
@Immutable
data class CSVState(
    val step: CSVStep,
    val fields: CsvFields,
    val columns: ImmutableList<CsvColumn> = persistentListOf(),
    /** Whether there are amounts with a minus. */
    val hasNegative: Boolean = false,
    /** The different texts of the type's column, with what each means; null isn't known. */
    val types: ImmutableList<Pair<String, TransactionType?>> = persistentListOf(),
    /** A date that can be read in two ways. */
    val unclearDate: String? = null,
    val accounts: ImmutableList<Account> = persistentListOf(),
    val canContinue: Boolean = false,
    /** Whether the file that was picked couldn't be read. */
    val isUnreadable: Boolean = false,
    val progressPercent: Int = 0,
    val result: ImportResult? = null,
)

/** One page each. */
enum class CSVStep { File, Amount, Type, Date, Account, Optional, Importing, Result }

/** A column's name, and some of what it says. */
@Immutable
data class CsvColumn(val index: Int, val name: String, val samples: String)
