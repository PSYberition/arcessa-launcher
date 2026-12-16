package com.psyberition.arcessa.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.psyberition.arcessa.R
import com.psyberition.arcessa.data.CellState
import com.psyberition.arcessa.data.GridCardState
import com.psyberition.arcessa.data.GridPicker
import com.psyberition.arcessa.data.GridSpec
import com.psyberition.arcessa.data.HandOrder

/** The smallest touch target of a picker cell or an Auto switch row. */
internal val PickerTouchTarget = 48.dp

/**
 * A surface's grid size card in Settings: the size as picked, an Auto switch each for columns and
 * rows, and a grid of cells that fills like the screens do (bottom row first, from the thumb's corner,
 * see [HandOrder.columnsAt]). Tapping a cell picks that many columns and rows, except on an axis that
 * is on Auto (see [GridPicker.pick]). The surface's default size is ringed. Changes apply at once.
 * The cells never scroll sideways: all of them are drawn, each at least 48dp wide where the card is wide enough.
 */
@Composable
internal fun GridSizeCard(
    entry: SettingEntry,
    state: GridCardState,
    iconOnRight: Boolean,
    corners: CardCorners,
    onChange: (GridSpec) -> Unit,
    onInfo: () -> Unit,
) {
    val surface = LocalSurface.current
    val shape = remember(corners) { corners.toShape() }
    val leftHanded = LocalHandedness.current == Handedness.Left
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .surfaceFill(surface, shape)
            .padding(horizontal = CardInnerHorizontalPadding, vertical = CardInnerVerticalPadding),
    ) {
        // Title row: the glyph on the outer edge like every settings card, the info button opposite.
        Row(Modifier.fillMaxWidth().heightIn(min = CardIconSize), verticalAlignment = Alignment.CenterVertically) {
            val glyph: @Composable () -> Unit = {
                Box(Modifier.size(CardIconSize), contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(R.drawable.ic_apps),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(surface.content),
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            val title: @Composable (Modifier) -> Unit = { m ->
                Column(m) {
                    Text(
                        entry.title,
                        modifier = Modifier.fillMaxWidth(),
                        color = surface.content,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium.copy(shadow = surface.contentShadow),
                        textAlign = if (iconOnRight) TextAlign.End else TextAlign.Start,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val default = GridPicker.defaultLabel(state)
                    Text(
                        GridPicker.valueLabel(state) + if (default != null) "  ·  default $default" else "",
                        modifier = Modifier.fillMaxWidth(),
                        color = surface.contentMuted,
                        style = MaterialTheme.typography.bodySmall.copy(shadow = surface.contentShadow),
                        textAlign = if (iconOnRight) TextAlign.End else TextAlign.Start,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val info: @Composable () -> Unit = { if (entry.description != null) InfoButton(entry.title, onInfo) }
            if (infoButtonOnLeft(iconOnRight)) info()
            if (!iconOnRight) { glyph(); Spacer(Modifier.width(CardIconLabelSpacing)) }
            title(Modifier.weight(1f))
            if (iconOnRight) { Spacer(Modifier.width(CardIconLabelSpacing)); glyph() }
            if (!infoButtonOnLeft(iconOnRight)) info()
        }
        AutoSwitchRow(
            label = "Columns",
            value = GridPicker.columnsLabel(state),
            auto = state.columns == null,
            onToggle = { onChange(state.spec(columns = GridPicker.toggleColumnsAuto(state))) },
            description = "Auto columns, " + state.surface.label,
        )
        if (state.rowsChoosable) {
            AutoSwitchRow(
                label = "Rows",
                value = GridPicker.rowsLabel(state),
                auto = state.rows == null,
                onToggle = { onChange(state.spec(rows = GridPicker.toggleRowsAuto(state))) },
                description = "Auto rows, " + state.surface.label,
            )
        }
        // The cells fill like the grids do and sit at the thumb's side. The top row is the highest row number.
        BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            val cell = minOf(PickerTouchTarget, maxWidth / state.maxColumns)
            val gridRows = if (state.rowsChoosable) state.maxRows else 1
            Box(Modifier.fillMaxWidth(), contentAlignment = if (leftHanded) Alignment.TopStart else Alignment.TopEnd) {
                Column {
                    for (row in gridRows downTo 1) {
                        Row {
                            for (position in 0 until state.maxColumns) {
                                val column = HandOrder.columnsAt(position, state.maxColumns, leftHanded)
                                PickerCell(state, column, row, cell) {
                                    val (c, r) = GridPicker.pick(state, column, row)
                                    onChange(state.spec(columns = c, rows = r))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A row with a name, its value and an Auto switch; the whole row is the 48dp touch target. */
@Composable
private fun AutoSwitchRow(label: String, value: String, auto: Boolean, onToggle: () -> Unit, description: String) {
    val surface = LocalSurface.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = PickerTouchTarget)
            .clip(RoundedCornerShape(12.dp))
            .toggleable(value = auto, role = Role.Switch, onValueChange = { onToggle() })
            .semantics { contentDescription = description }
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = surface.content, style = MaterialTheme.typography.bodyLarge)
            Text(value, color = surface.contentMuted, style = MaterialTheme.typography.bodySmall)
        }
        Text("Auto", color = surface.content, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.width(10.dp))
        MiniSwitch(auto)
    }
}

/** One cell of the picker: a 48dp touch target around the visible cell, ringed when it is the default size. */
@Composable
private fun PickerCell(state: GridCardState, column: Int, row: Int, size: androidx.compose.ui.unit.Dp, onPick: () -> Unit) {
    val content = LocalSurface.current.content
    val lit = GridPicker.cell(state, column, row)
    val isDefault = GridPicker.isDefault(state, column, row)
    val sizeText = if (state.rowsChoosable) "$column by $row" else if (column == 1) "1 column" else "$column columns"
    val picked = state.columns == column && (!state.rowsChoosable || state.rows == row)
    Box(
        Modifier
            .size(width = size, height = PickerTouchTarget)
            .clickable(onClick = onPick)
            .semantics {
                role = Role.Button
                contentDescription = sizeText + ", " + state.surface.label + if (isDefault) ", default size" else ""
                selected = picked
            },
        contentAlignment = Alignment.Center,
    ) {
        val alpha = when (lit) {
            CellState.On -> 0.85f
            CellState.Auto -> 0.4f
            CellState.Off -> 0.15f
        }
        Box(
            Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(content.copy(alpha = alpha))
                .then(if (isDefault) Modifier.border(2.dp, content, RoundedCornerShape(6.dp)) else Modifier),
        )
    }
}
