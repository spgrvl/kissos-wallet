package com.spgrvl.kissos.onboarding

import androidx.compose.runtime.Immutable
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateAccountData

/** An account offered during setup. Only the selected ones are created, when setup finishes. */
@Immutable
data class AccountChoice(
    val data: CreateAccountData,
    val selected: Boolean,
)

/** Moves the accounts that were in the old base currency to the new one. */
internal fun List<AccountChoice>.withBaseCurrency(old: String, new: String): List<AccountChoice> =
    map { choice ->
        if (choice.data.currency == old) {
            choice.copy(data = choice.data.copy(currency = new))
        } else {
            choice
        }
    }

internal fun List<AccountChoice>.updated(
    index: Int,
    update: (AccountChoice) -> AccountChoice,
): List<AccountChoice> = mapIndexed { i, choice -> if (i == index) update(choice) else choice }
