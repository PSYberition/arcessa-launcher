package com.psyberition.arcessa.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.psyberition.arcessa.data.DockFull
import com.psyberition.arcessa.data.DockFullPrompt
import kotlinx.coroutines.delay

/**
 * The snackbar for a favorite that did not fit the dock: it says the dock is full and its action,
 * [DockFull.ACTION], goes straight to the dock's grid size card in Settings. It leaves by itself after
 * [DockFull.SHOW_MILLIS]; a new [prompt] starts the wait again. The action sits on the thumb's side.
 */
@Composable
fun DockFullSnackbar(
    prompt: DockFullPrompt?,
    bottomClearance: Dp,
    onAction: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (prompt == null) return
    LaunchedEffect(prompt.id) {
        delay(DockFull.SHOW_MILLIS)
        onDismiss()
    }
    val surface = LocalSurface.current
    val shape = RoundedCornerShape(CardCornerRadius)
    Box(Modifier.fillMaxSize().padding(horizontal = CardHorizontalMargin).padding(bottom = bottomClearance), contentAlignment = Alignment.BottomCenter) {
        Row(
            Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .clip(shape)
                .surfaceFill(surface, shape)
                .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, LocalHandedness.current.horizontalAlignment),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val text: @Composable (Modifier) -> Unit = {
                Text(
                    DockFull.message(prompt.capacity),
                    modifier = it,
                    color = surface.content,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            val action: @Composable () -> Unit = {
                PillButton(DockFull.ACTION, onAction, primary = true)
            }
            if (LocalHandedness.current == Handedness.Left) {
                action(); text(Modifier.weight(1f))
            } else {
                text(Modifier.weight(1f)); action()
            }
        }
    }
}
