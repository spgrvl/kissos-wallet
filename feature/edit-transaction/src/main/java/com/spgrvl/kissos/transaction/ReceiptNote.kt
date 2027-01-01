package com.spgrvl.kissos.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.Orange
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.ui.R

private const val BackgroundAlpha = 0.16f

/** How the scanned receipt is doing. */
@Immutable
data class ReceiptNote(val kind: Kind, val title: String, val text: String) {
    enum class Kind {
        /** Being looked up: what's still empty may be filled in. */
        Reading,
        Found,

        /** Looked up again later. */
        Later,
        Problem,
    }
}

@Composable
internal fun ReceiptNoteCard(note: ReceiptNote, modifier: Modifier = Modifier) {
    val color = when (note.kind) {
        ReceiptNote.Kind.Reading -> UI.colors.primary
        ReceiptNote.Kind.Found -> UI.colors.green
        ReceiptNote.Kind.Later, ReceiptNote.Kind.Problem -> Orange
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .background(color.copy(alpha = BackgroundAlpha), RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
            // Read aloud when it changes
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .testTag("receipt_note"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (note.kind == ReceiptNote.Kind.Reading) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = color, strokeWidth = 3.dp)
        } else {
            Icon(
                modifier = Modifier.size(24.dp),
                painter = painterResource(
                    when (note.kind) {
                        ReceiptNote.Kind.Found -> R.drawable.ic_check
                        ReceiptNote.Kind.Later -> R.drawable.ic_vue_main_clock
                        else -> R.drawable.ic_vue_money_receipt_empty
                    }
                ),
                contentDescription = null,
                tint = color,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(text = note.title, style = UI.typo.nB2.style(fontWeight = FontWeight.Bold))
            if (note.text.isNotBlank()) {
                Text(text = note.text, style = UI.typo.nC.style(fontWeight = FontWeight.Medium))
            }
        }
    }
}

/** Where the transaction comes from, e.g. a loan. */
@Composable
internal fun CaptionText(text: String, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier.padding(horizontal = 24.dp),
        text = text,
        textAlign = TextAlign.Center,
        style = UI.typo.nB2.style(color = UI.colors.mediumInverse, fontWeight = FontWeight.Normal)
    )
}
