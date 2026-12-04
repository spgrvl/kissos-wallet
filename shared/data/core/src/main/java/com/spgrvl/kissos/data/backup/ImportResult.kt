package com.spgrvl.kissos.data.backup

import kotlinx.collections.immutable.ImmutableList

@Suppress("DataClassDefaultValues")
data class ImportResult(
    val rowsFound: Int,
    val transactionsImported: Int,
    val accountsImported: Int,
    val categoriesImported: Int,
    val failedRows: ImmutableList<CSVRow>,
    /** Bank apps whose notifications Kissos read on the old phone, restored from a backup. */
    val bankAppsRestored: Int = 0,
) {
    /**
     * Whether the import worked: most rows became transactions, or a backup without transactions still
     * brought accounts or categories (a failed import brings nothing).
     */
    val succeeded: Boolean
        get() = (transactionsImported > 0 && transactionsImported > rowsFound / 2) ||
            (rowsFound == 0 && (accountsImported > 0 || categoriesImported > 0))
}
