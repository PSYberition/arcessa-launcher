package com.psyberition.arcessa.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.psyberition.arcessa.R
import com.psyberition.arcessa.data.HandOrder
import com.psyberition.arcessa.data.HomeFolders

/**
 * A folder's icon (#143): a 2 x 2 mini grid of the first apps in it, placed by [HandOrder] like every
 * other grid (the first app in the thumb corner of the bottom row). An empty folder shows a plain grid glyph.
 */
@Composable
internal fun FolderPreview(item: FolderItem, size: Dp, actions: ResultActions, iconEpoch: Int) {
    val keys = item.previewKeys
    val count = keys.size.coerceAtMost(HomeFolders.PREVIEW_COUNT)
    val leftHanded = LocalHandedness.current == Handedness.Left
    val shape = RoundedCornerShape(size / 4)
    Box(
        Modifier
            .size(size)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.18f))
            .padding(size * 0.08f),
    ) {
        if (count == 0) {
            Image(
                painter = painterResource(R.drawable.ic_apps),
                contentDescription = null,
                colorFilter = ColorFilter.tint(Color.White),
                modifier = Modifier.fillMaxSize().padding(size / 6),
            )
            return@Box
        }
        val columns = 2
        val rows = (count + columns - 1) / columns
        // The filled rows sit at the bottom of the 2 x 2 frame; slots are counted as HandOrder draws them.
        val filled = HashSet<Int>()
        for (i in 0 until count) filled += HandOrder.slotOf(i, count, columns, leftHanded)
        Column(Modifier.fillMaxSize()) {
            for (drawRow in 0 until 2) {
                val row = drawRow - (2 - rows)
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (column in 0 until columns) {
                        val slot = row * columns + column
                        Box(Modifier.weight(1f).fillMaxHeight().padding(size * 0.03f)) {
                            if (row >= 0 && slot in filled) {
                                val key = keys[HandOrder.indexAt(slot, count, columns, leftHanded)]
                                val icon by rememberRenderedIcon(key, actions, iconEpoch)
                                icon?.let { Image(bitmap = it.image, contentDescription = null, modifier = Modifier.fillMaxSize()) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The overlay of Home folder [tag] (#143): the apps that carry the tag, in the shared grid (bottom-up,
 * thumb-first). Tap the title to rename the folder (renames the tag); tap an app to open it; hold one for
 * its menu, where Remove from the folder comes first. "Add or remove apps" opens the tag editor.
 */
@Composable
internal fun FolderDialog(tag: String, dir: Directory, vm: AppListViewModel, setOverlay: (Overlay?) -> Unit) {
    val dismiss = { setOverlay(null) }
    val folder = dir.folder(tag)
    if (folder == null) {
        dismiss()
        return
    }
    val leftHanded = LocalHandedness.current == Handedness.Left
    val currentSetOverlay by rememberUpdatedState(setOverlay)
    val actions = remember(vm, tag) {
        ResultActions(
            cachedIcon = vm::cachedIcon,
            loadIcon = vm::loadIcon,
            cachedBadge = vm::cachedBadge,
            loadBadge = vm::loadBadge,
            onClick = { item ->
                if (item is AppItem) {
                    currentSetOverlay(null)
                    vm.launch(item.app)
                }
            },
            onLongClick = { item -> currentSetOverlay(Overlay.Menu(item, MenuSource.Grid, folderTag = tag)) },
        )
    }
    val items = remember(folder) { folder.apps.map(::AppItem) }
    LauncherDialog(dismiss) {
        InlineRenameName(
            name = folder.tag,
            original = folder.tag,
            onCommit = { typed ->
                val renamed = vm.renameFolder(folder.tag, typed)
                if (renamed != null && renamed != folder.tag) setOverlay(Overlay.Folder(renamed))
            },
            style = dialogTitleStyle(),
            color = LocalSurface.current.content,
            textAlign = if (leftHanded) TextAlign.Start else TextAlign.End,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        )
        if (items.isEmpty()) {
            Text(
                "Nothing in this folder yet. Apps tagged ${folder.tag} show up here.",
                color = LocalSurface.current.content,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = if (leftHanded) TextAlign.Start else TextAlign.End,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
            )
        } else {
            ResultList(
                items = items,
                actions = actions,
                columns = 2,
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).padding(horizontal = 12.dp),
            )
        }
        Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 12.dp)) {
            ActionRow(R.drawable.ic_edit, "Add or remove apps") {
                dismiss()
                vm.startTagEdit(folder.tag)
            }
        }
    }
}
