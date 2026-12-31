package com.spgrvl.kissos.legacy.datamodel.temp

import com.spgrvl.kissos.data.db.entity.BudgetEntity
import com.spgrvl.kissos.legacy.datamodel.Budget

fun BudgetEntity.toLegacyDomain(): Budget = Budget(
    name = name,
    amount = amount,
    categoryIdsSerialized = categoryIdsSerialized,
    accountIdsSerialized = accountIdsSerialized,
    isSynced = isSynced,
    isDeleted = isDeleted,
    orderId = orderId,
    id = id
)
