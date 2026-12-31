package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.navigation.navigation

/** A page of rows, e.g. settings: the back button, the [title] and the rows in [content]. */
@Composable
fun MenuPage(
    title: String,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    val nav = navigation()
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        stickyHeader {
            KissosToolbar(onBack = { nav.onBackPressed() })
        }
        item {
            Text(
                modifier = Modifier
                    .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 12.dp)
                    .semantics { heading() },
                text = title,
                style = UI.typo.h2.style(fontWeight = FontWeight.Black)
            )
        }
        content()
        item {
            Spacer(Modifier.height(48.dp))
        }
    }
}

/** The name of a group of rows. */
@Composable
fun MenuSection(text: String, modifier: Modifier = Modifier, spaceAbove: Dp = 24.dp) {
    Text(
        modifier = modifier
            .padding(start = 24.dp, end = 24.dp, top = spaceAbove, bottom = 4.dp)
            .semantics { heading() },
        text = text,
        // The other font draws digits at different heights
        style = (if (text.any { it.isDigit() }) UI.typo.nB2 else UI.typo.b2).style(
            color = secondaryTextColor,
            fontWeight = FontWeight.Bold,
        )
    )
}
