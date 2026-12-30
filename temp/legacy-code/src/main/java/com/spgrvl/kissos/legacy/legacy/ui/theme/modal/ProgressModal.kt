package com.spgrvl.kissos.wallet.ui.theme.modal

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.utils.consumeClicks
import com.spgrvl.kissos.legacy.utils.rememberInteractionSource
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AboveSheets
import java.util.UUID

private val Scrim = Color(0x73111114)

/** While Kissos does something that can't be interrupted; [description] says what. */
@SuppressLint("ComposeModifierMissing")
@Composable
fun BoxScope.ProgressModal(description: String, visible: Boolean) {
    // The phone's back button waits too
    AddModalBackHandling(modalId = remember { UUID.randomUUID() }, visible = visible, action = {})
    if (!visible) return
    Box(
        modifier = Modifier
            .zIndex(AboveSheets)
            .fillMaxSize()
            .background(Scrim)
            .consumeClicks(rememberInteractionSource()),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .background(UI.colors.pure, RoundedCornerShape(28.dp))
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(56.dp),
                color = UI.colors.primary,
                trackColor = UI.colors.medium,
                strokeWidth = 6.dp,
            )
            Text(
                modifier = Modifier.semantics { heading() },
                text = stringResource(R.string.please_wait),
                textAlign = TextAlign.Center,
                style = UI.typo.nB1.style(fontWeight = FontWeight.Black).copy(fontSize = 22.sp)
            )
            Text(
                text = description,
                textAlign = TextAlign.Center,
                style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
            )
        }
    }
}
