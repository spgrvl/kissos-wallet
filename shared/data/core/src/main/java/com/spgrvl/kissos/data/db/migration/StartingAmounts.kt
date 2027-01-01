package com.spgrvl.kissos.data.db.migration

/** Before they were marked, starting amounts were saved as a balance correction, the account's first transaction. */
const val MarkStartingAmounts = "UPDATE transactions SET isStartingAmount = 1, " +
    "title = CASE title WHEN 'Adjust balance' THEN 'Starting amount' ELSE 'Αρχικό ποσό' END " +
    "WHERE title IN ('Adjust balance', 'Διόρθωση υπολοίπου') AND type IN ('INCOME', 'EXPENSE') " +
    "AND isDeleted = 0 AND dateTime IS NOT NULL AND categoryId IS NULL AND loanId IS NULL " +
    "AND NOT EXISTS (SELECT 1 FROM transactions AS other WHERE other.id != transactions.id " +
    "AND other.isDeleted = 0 AND other.dateTime <= transactions.dateTime " +
    "AND (other.accountId = transactions.accountId OR other.toAccountId = transactions.accountId))"
