package com.psyberition.arcessa.ui

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.psyberition.arcessa.R
import com.psyberition.arcessa.data.filterByLabel

/**
 * The hidden apps drawer's add picker (#112): which visible apps it lists for a search, and which
 * ones are picked. Pure, so it is unit-tested.
 */
object HideAppsPicker {
    /** The apps matching [query], the same matching the app drawer uses (names and tags). */
    fun <T> filter(apps: List<T>, query: String, label: (T) -> String, tags: (T) -> List<String> = { emptyList() }): List<T> =
        filterByLabel(apps, query, label, tags = tags)

    /** [selected] with [key] added, or removed when it was already picked. */
    fun toggle(selected: Set<String>, key: String): Set<String> =
        if (key in selected) selected - key else selected + key

    /** The picked keys that are still among [visibleKeys], in list order. */
    fun toHide(visibleKeys: List<String>, selected: Set<String>): List<String> =
        visibleKeys.filter { it in selected }

    /** Why confirming does nothing, or null when something is picked. */
    fun confirmBlockedReason(selected: Set<String>): String? =
        if (selected.isEmpty()) "Pick at least one app to hide." else null
}

/**
 * Picks visible apps to hide, searchable and multi-select. Only opened from inside the unlocked
 * hidden apps drawer. Confirming hides every picked app through [onHide].
 */
@Composable
fun HideAppsPickerDialog(
    directory: Directory,
    columns: Int,
    vm: AppListViewModel,
    iconEpoch: Int,
    onHide: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val surface = LocalSurface.current
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf(emptySet<String>()) }
    val all = remember(directory) { directory.appResults("") }
    val shown = remember(all, query) { HideAppsPicker.filter(all, query, { it.label }, tags = { (it as? AppItem)?.app?.tags.orEmpty() }) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth()
                .clip(DialogShape)
                .surfaceFill(surface, DialogShape)
                .padding(vertical = 12.dp),
        ) {
            Text(
                text = "Hide apps",
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                color = surface.content,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
            )
            DialogTextField(
                value = query,
                onValueChange = { query = it },
                hint = "Search apps",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
            )
            Box(Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 360.dp).padding(horizontal = 8.dp, vertical = 6.dp)) {
                SharedGrid(
                    items = shown,
                    key = { it.key },
                    columns = columns.coerceIn(1, 2),
                    modifier = Modifier.fillMaxSize(),
                ) { item, _, _ ->
                    PickerCard(item, item.key in selected, vm, iconEpoch) { selected = HideAppsPicker.toggle(selected, item.key) }
                }
                if (shown.isEmpty()) {
                    Text(
                        text = if (all.isEmpty()) "No apps to hide." else "No matches.",
                        modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                        color = surface.contentMuted,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            // The buttons sit below the grid, at the bottom of the dialog.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, LocalHandedness.current.horizontalAlignment),
            ) {
                    // Hide sits in the thumb corner: rightmost for right-handed, leftmost for left-handed.
                    val leftHanded = LocalHandedness.current == Handedness.Left
                    val cancel = @Composable { PillButton("Cancel", onDismiss) }
                    val hide = @Composable {
                    PillButton(
                        if (selected.isEmpty()) "Hide" else "Hide " + selected.size,
                        // With nothing picked it looks disabled (greyed) but still answers the tap with
                        // why, so it is not disabled outright.
                        onClick = {
                            val blocked = HideAppsPicker.confirmBlockedReason(selected)
                            if (blocked != null) Toast.makeText(context, blocked, Toast.LENGTH_SHORT).show()
                            else onHide(HideAppsPicker.toHide(all.map { it.key }, selected))
                        },
                        primary = true,
                        dimmed = selected.isEmpty(),
                    )
                    }
                    if (com.psyberition.arcessa.data.HandOrder.mirrored(leftHanded)) {
                        cancel()
                        hide()
                    } else {
                        hide()
                        cancel()
                    }
                }
            }
        }
    }

/** One app card in the picker, drawn like the drawer's cards; picked ones get a check mark. */
@Composable
private fun PickerCard(item: HomeItem, picked: Boolean, vm: AppListViewModel, iconEpoch: Int, onClick: () -> Unit) {
    val surface = LocalSurface.current
    val icon by produceState(vm.cachedIcon(item.iconKey), item.iconKey, iconEpoch) {
        value = vm.cachedIcon(item.iconKey) ?: vm.loadIcon(item.iconKey)
    }
    val shape = RoundedCornerShape(if (picked) 20.dp else 14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(shape)
            .cardSurface(if (picked) surface.selected else surface.control, shape, if (picked) surface.content else null)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = item.label
                selected = picked
            }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val shown = icon
        if (shown != null) Image(shown.image, contentDescription = null, modifier = Modifier.size(32.dp))
        else Spacer(Modifier.size(32.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = item.label,
            modifier = Modifier.weight(1f),
            color = surface.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (picked) {
            Image(
                painter = androidx.compose.ui.res.painterResource(R.drawable.ic_check),
                contentDescription = null,
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(surface.content),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
