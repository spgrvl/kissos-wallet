package com.spgrvl.kissos.planned.edit

import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.IntervalType
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.navigation.EditPlannedScreen
import kotlinx.collections.immutable.ImmutableList
import java.time.LocalDateTime
import javax.annotation.concurrent.Immutable

@Immutable
data class EditPlannedScreenState(
    /** The page that the rest belongs to; the view model outlives its pages. */
    val screen: EditPlannedScreen?,
    val currency: String,
    val categories: ImmutableList<Category>,
    val accounts: ImmutableList<Account>,
    val transactionType: TransactionType,
    val nextPayment: LocalDateTime?,
    val intervalN: Int?,
    val intervalType: IntervalType?,
    val oneTime: Boolean,
    val account: Account?,
    val category: Category?,
    val amount: Double,
    val title: String?,
    val description: String?,
)
