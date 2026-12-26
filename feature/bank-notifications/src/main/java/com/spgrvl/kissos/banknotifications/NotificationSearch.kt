package com.spgrvl.kissos.banknotifications

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.navigation.EditTransactionScreen
import com.spgrvl.kissos.navigation.Screen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.R
import kotlinx.coroutines.delay
import java.text.Normalizer

private val Accents = Regex("\\p{Mn}+")
private val Spaces = Regex("\\s+")

/** Without what people skip when they search: accents, capitals, the final sigma, € and the decimal comma. */
internal fun String.forSearch(): String = Normalizer.normalize(this, Normalizer.Form.NFD)
    .replace(Accents, "")
    .lowercase()
    .replace('ς', 'σ')
    .replace(',', '.')
    .replace('€', ' ')

/** Whether every word of [query] is in [searchable], a text already prepared with [forSearch]. */
internal fun matchesSearch(searchable: String, query: String): Boolean =
    query.forSearch().split(Spaces).all { it.trim('.') in searchable }

/** Clears the search when the user leaves [screen], but not when they only open a payment from it to edit it. */
@Composable
internal fun ClearSearchOnLeave(screen: Screen, onClear: () -> Unit) {
    val nav = navigation()
    val clear by rememberUpdatedState(onClear)
    DisposableEffect(nav, screen) {
        onDispose {
            val next = nav.currentScreen
            // It's still the same screen when only the activity is recreated, e.g. on rotation.
            if (next != screen && next !is EditTransactionScreen) clear()
        }
    }
}

@Composable
internal fun NothingFound() {
    Text(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        text = stringResource(R.string.search_nothing_found),
        style = UI.typo.nB2.style(color = UI.colors.mediumInverse, fontWeight = FontWeight.Normal)
    )
}

/** A spinner, only if loading takes long enough to notice. */
@Composable
internal fun Loading() {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(LoadingDelayMs)
        visible = true
    }
    if (visible) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(modifier = Modifier.size(32.dp), color = UI.colors.primary)
        }
    }
}

private const val LoadingDelayMs = 300L
