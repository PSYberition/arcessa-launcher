package com.psyberition.arcessa.ui
// The folder dialog that lived here was removed (#143 review): tapping a folder opens the app drawer filtered to its tag.

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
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
