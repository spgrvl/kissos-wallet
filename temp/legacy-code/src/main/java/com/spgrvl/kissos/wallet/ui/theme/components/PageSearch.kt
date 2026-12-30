package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.legacy.ui.SearchInput

/** The search field over a page's list. The keyboard opens only when it's tapped. */
@Composable
fun PageSearch(
    typed: TextFieldValue,
    hint: String,
    onType: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
        SearchInput(
            searchQueryTextFieldValue = typed,
            hint = hint,
            focus = false,
            showClearIcon = typed.text.isNotEmpty(),
            onSetSearchQueryTextField = onType,
        )
    }
}
