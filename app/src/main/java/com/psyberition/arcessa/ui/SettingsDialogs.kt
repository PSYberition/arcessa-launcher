package com.psyberition.arcessa.ui

import android.os.Build

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.psyberition.arcessa.data.GridSettings
import com.psyberition.arcessa.data.DockRows
import com.psyberition.arcessa.data.GridSize
import com.psyberition.arcessa.data.GridSpec
import com.psyberition.arcessa.data.GridSurface
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.text.input.ImeAction
import com.psyberition.arcessa.R
import com.psyberition.arcessa.data.AppEntry
import com.psyberition.arcessa.data.History
import com.psyberition.arcessa.data.IconPackInfo
import com.psyberition.arcessa.data.IconShape
import com.psyberition.arcessa.data.DockSort
import com.psyberition.arcessa.data.SurfaceStyle
import com.psyberition.arcessa.data.WallpaperTarget
import com.psyberition.arcessa.data.filterByLabel
import com.psyberition.arcessa.data.iconShapePath
import com.psyberition.arcessa.data.SettingAvailability
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.draw.alpha

/** Which settings dialog is open. */
enum class SettingsDialog { IconPack, HistoryMax, DefaultCall, DefaultMessage, IconShape, SurfaceStyle, ResetHistory, FactoryReset, DefaultSearch, SearchApps, WallpaperTarget, Tags, HistoryExcluded, DockOrder, HomeMode, GridSize }

internal val DialogShape = RoundedCornerShape(28.dp)
private val DialogOptionIconSize = 32.dp

/** Picks the icon pack. Choosing an option applies it and closes the dialog. */
@Composable
fun IconPackDialog(
    packs: List<IconPackInfo>?,
    selected: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsDialogFrame(title = "Icon pack", onDismiss = onDismiss) {
        DialogOptionRow("System icons", selected == null, { onSelect(null) }) {
            Spacer(Modifier.size(DialogOptionIconSize))
        }
        when {
            packs == null -> DialogNote("Looking for icon packs…")
            packs.isEmpty() -> DialogNote("No icon packs installed. Install one and it will show up here.")
            else -> for (pack in packs) {
                DialogOptionRow(pack.label, pack.packageName == selected, { onSelect(pack.packageName) }) {
                    val icon = remember(pack.packageName) { pack.icon?.asImageBitmap() }
                    if (icon != null) Image(icon, contentDescription = null, modifier = Modifier.size(DialogOptionIconSize))
                    else Spacer(Modifier.size(DialogOptionIconSize))
                }
            }
        }
        DialogNote("Try Pix Material Expressive")
    }
}

/**
 * Picks favorites during the tutorial: the apps, alphabetical, each with a star showing whether it is
 * in the favorites row. Tapping one adds or removes it right away; Done or Back returns to the tutorial.
 */
@Composable
fun FavoritesPickerDialog(
    apps: List<HomeItem>,
    isFavorite: (HomeItem) -> Boolean,
    onToggle: (HomeItem) -> Unit,
    onDismiss: () -> Unit,
    vm: AppListViewModel,
    iconEpoch: Int,
) {
    val surface = LocalSurface.current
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
                text = "Choose favorites",
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                color = surface.content,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
            )
            DialogNote("Tap an app to add it to your favorites, or tap it again to remove it.")
            LazyColumn(
                Modifier
                    .heightIn(max = 380.dp)
                    .padding(horizontal = 8.dp),
            ) {
                items(apps, key = { it.key }) { item ->
                    val favorite = isFavorite(item)
                    DialogOptionRow(
                        item.label,
                        favorite,
                        { onToggle(item) },
                        trailing = {
                            Image(
                                painter = painterResource(if (favorite) R.drawable.ic_star else R.drawable.ic_star_border),
                                contentDescription = if (favorite) "Favorite" else null,
                                colorFilter = ColorFilter.tint(if (favorite) surface.content else surface.contentMuted),
                                modifier = Modifier.size(22.dp),
                            )
                        },
                    ) {
                        PickerAppIcon(item.iconKey, vm, iconEpoch)
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, LocalHandedness.current.horizontalAlignment),
            ) {
                PillButton("Done", onDismiss, primary = true)
            }
        }
    }
}

/** An app's icon in the favorites picker, following icon pack and style changes. */
@Composable
private fun PickerAppIcon(iconKey: String, vm: AppListViewModel, iconEpoch: Int) {
    val icon by produceState(vm.cachedIcon(iconKey), iconKey, iconEpoch) {
        value = vm.cachedIcon(iconKey) ?: vm.loadIcon(iconKey)
    }
    val shown = icon
    if (shown != null) Image(shown.image, contentDescription = null, modifier = Modifier.size(DialogOptionIconSize))
    else Spacer(Modifier.size(DialogOptionIconSize))
}

/**
 * Sets how many entries History shows: a number from 1 to 100 typed in a field, or Default, which goes
 * back to what fits the screen ([fit], when known). History scrolls only when the number is more than fits.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun HistoryMaxDialog(
    current: Int?,
    fit: Int?,
    onSave: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf((current ?: fit)?.toString().orEmpty()) }
    val parsed = History.parseLimit(text)
    val invalid = text.isNotEmpty() && parsed == null
    LauncherDialog(onDismiss) {
        DialogTitle("Max history")
        Column(Modifier.padding(horizontal = 24.dp)) {
            DialogTextField(
                value = text,
                onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) text = it },
                hint = "Number of entries",
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                onDone = { parsed?.let(onSave) },
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = when {
                    invalid -> "Enter a number from 1 to ${History.MAX_ENTRIES}."
                    fit != null -> "Default: $fit, which is what fits on your screen. History scrolls only if the number is higher."
                    else -> "Default: as many as fit on your screen. History scrolls only if the number is higher."
                },
                color = if (invalid) androidx.compose.ui.graphics.Color(0xFFE57373) else LocalSurface.current.contentMuted,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        androidx.compose.foundation.layout.FlowRow(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, LocalHandedness.current.horizontalAlignment),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PillButton("Default", { onSave(null) })
            PillButton("Cancel", onDismiss)
            PillButton("Save", { parsed?.let(onSave) }, primary = true, enabled = parsed != null)
        }
    }
}

/**
 * Picks the app a contact card's Call or Message button uses without asking: one of [choices], or
 * "Ask when there's a choice", which clears the default. Choosing applies it and closes the dialog.
 */
@Composable
fun LauncherDefaultDialog(
    action: com.psyberition.arcessa.data.ContactAction,
    selected: String?,
    choices: List<com.psyberition.arcessa.data.ActionOption>?,
    vm: AppListViewModel,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val title = if (action == com.psyberition.arcessa.data.ContactAction.Call) "Default for Call" else "Default for Message"
    SettingsDialogFrame(title = title, onDismiss = onDismiss) {
        DialogOptionRow("Ask when there's a choice", selected == null, { onSelect(null) }) {
            Spacer(Modifier.size(DialogOptionIconSize))
        }
        when {
            choices == null -> DialogNote("Looking for apps…")
            else -> for (choice in choices) {
                DialogOptionRow(choice.label, choice.packageName == selected, { onSelect(choice.packageName) }) {
                    PackageIcon(choice.packageName, vm, DialogOptionIconSize)
                }
            }
        }
        DialogNote(
            "Used by every contact's ${if (action == com.psyberition.arcessa.data.ContactAction.Call) "Call" else "Message"} button. " +
                "A contact without that app still gets the chooser, or the usual phone or SMS app.",
        )
    }
}

/**
 * Every installed app, with a switch for "exclude from history". The switch is the lasting flag:
 * hiding an app also keeps it out of history, without turning this on.
 */
@Composable
fun HistoryExcludedDialog(
    apps: List<AppEntry>,
    excluded: Set<String>,
    vm: AppListViewModel,
    onToggle: (AppEntry, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(apps, query) { filterByLabel(apps, query, { it.label }, tags = { it.tags }) }
    LauncherPanel(onDismiss) {
        DialogTitle("Excluded from history")
        DialogTextField(
            value = query,
            onValueChange = { query = it },
            hint = "Search apps",
            modifier = Modifier.padding(horizontal = 16.dp),
            imeAction = ImeAction.Search,
        )
        DialogNote("On means the app never returns to history.")
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
            items(shown, key = { it.key }) { app ->
                val on = app.key in excluded
                DialogOptionRow(
                    label = app.label,
                    selected = false,
                    onClick = { onToggle(app, !on) },
                    trailing = { MiniSwitch(on) },
                ) {
                    Box(Modifier.size(28.dp)) { KeyIcon(app.linkKey, vm, 28.dp) }
                }
            }
            if (shown.isEmpty()) {
                item(key = "empty") {
                    DialogNote(if (query.isBlank()) "No apps installed." else "No matches.")
                }
            }
        }
    }
}

/** Where a picked photo goes: the home screen, the lock screen or both. Choosing an option applies it. */
@Composable
fun WallpaperTargetDialog(
    onSelect: (WallpaperTarget) -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsDialogFrame(title = "Set wallpaper on", onDismiss = onDismiss) {
        for (target in WallpaperTarget.entries) {
            DialogOptionRow(target.label, false, { onSelect(target) }) {
                Spacer(Modifier.size(DialogOptionIconSize))
            }
        }
    }
}

/** Picks the icon shape. Choosing an option applies it and closes the dialog. */
@Composable
fun IconShapeDialog(
    selected: IconShape,
    onSelect: (IconShape) -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsDialogFrame(title = "Icon shape", onDismiss = onDismiss) {
        for (shape in IconShape.entries) {
            DialogOptionRow(shape.label, shape == selected, { onSelect(shape) }) { ShapePreview(shape) }
        }
    }
}

/** Picks the surface style. Choosing an option applies it right away and closes the dialog. */
@Composable
fun SurfaceStyleDialog(
    selected: SurfaceStyle,
    onSelect: (SurfaceStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsDialogFrame(title = "Surface style", onDismiss = onDismiss) {
        // Every style is listed. One this device can't support (For you below Android 12) is shown
        // faded and struck through, can't be picked, and says why underneath.
        for (style in SurfaceStyle.entries) {
            val unavailable = if (style == SurfaceStyle.ForYou) {
                SettingAvailability.forYouStyleUnavailableReason(Build.VERSION.SDK_INT)
            } else {
                null
            }
            DialogOptionRow(
                style.label,
                style == selected,
                { if (unavailable == null) onSelect(style) },
                unavailableReason = unavailable,
            ) { SurfacePreview(style) }
        }
    }
}

/** Dock order: Custom, Recent or Most used. */
@Composable
fun DockOrderDialog(
    selected: DockSort,
    onSelect: (DockSort) -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsDialogFrame(title = "Dock order", onDismiss = onDismiss) {
        for (mode in DockSort.entries) {
            DialogOptionRow(
                label = mode.label,
                selected = mode == selected,
                onClick = { onSelect(mode) },
                subtitle = mode.summary,
            ) {
                Image(
                    painter = painterResource(
                        when (mode) {
                            DockSort.Custom -> R.drawable.ic_edit
                            DockSort.Recent -> R.drawable.ic_history
                            DockSort.MostUsed -> R.drawable.ic_star
                        },
                    ),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(LocalSurface.current.content),
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/** Settings > Home mode: what the area above the search bar shows while nothing is typed. */
@Composable
fun HomeModeDialog(
    selected: com.psyberition.arcessa.data.HomeMode,
    onSelect: (com.psyberition.arcessa.data.HomeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsDialogFrame(title = "Home mode", onDismiss = onDismiss) {
        for (mode in com.psyberition.arcessa.data.HomeMode.entries) {
            DialogOptionRow(
                label = mode.label,
                selected = mode == selected,
                onClick = { onSelect(mode) },
                subtitle = mode.summary,
            ) {
                Image(
                    painter = painterResource(
                        when (mode) {
                            com.psyberition.arcessa.data.HomeMode.Off -> R.drawable.ic_history
                            com.psyberition.arcessa.data.HomeMode.FreeArrange -> R.drawable.ic_home
                            com.psyberition.arcessa.data.HomeMode.Minimal -> R.drawable.ic_search
                        },
                    ),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(LocalSurface.current.content),
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/**
 * Settings > Grid size: for each screen, how many columns (Auto follows the screen) and whether
 * names show with the icons. Changes apply at once and the dialog stays open.
 * [autoColumns] is what Auto means right now for a surface, or null when it has no fixed number.
 */
@Composable
fun GridSizeDialog(
    settings: GridSettings,
    maxColumns: Int,
    autoColumns: (GridSurface) -> Int?,
    onChange: (GridSurface, GridSpec) -> Unit,
    onDismiss: () -> Unit,
    /** The dock's rows right now (within [maxDockRows]) and the most this screen allows. */
    dockRows: Int = 1,
    maxDockRows: Int = 1,
    onDockRows: (Int) -> Unit = {},
) {
    SettingsDialogFrame(title = "Grid size", onDismiss = onDismiss) {
        for (surface in GridSurface.entries.filter { it.configurable }) {
            val spec = settings[surface]
            Text(
                text = surface.label,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp),
                color = LocalSurface.current.contentMuted,
                style = MaterialTheme.typography.labelLarge,
            )
            ColumnStepperRow(
                surface = surface,
                columns = spec.columns,
                auto = autoColumns(surface),
                maxColumns = maxColumns,
                onColumns = { onChange(surface, spec.copy(columns = it)) },
            )
            if (surface == GridSurface.Dock) {
                StepperRow(
                    icon = R.drawable.ic_apps,
                    title = "Rows",
                    subtitle = if (maxDockRows <= 1) "One row fits this screen" else "Up to $maxDockRows on this screen. Fills from the bottom row",
                    value = DockRows.clamp(dockRows, maxDockRows).toString(),
                    lessDescription = "Fewer rows, Dock",
                    moreDescription = "More rows, Dock",
                    lessEnabled = dockRows > 1,
                    moreEnabled = dockRows < maxDockRows,
                    onLess = { onDockRows(DockRows.step(dockRows, up = false, max = maxDockRows)) },
                    onMore = { onDockRows(DockRows.step(dockRows, up = true, max = maxDockRows)) },
                )
            }
            DialogOptionRow(
                label = "Name tags",
                selected = false,
                onClick = { onChange(surface, spec.copy(labels = !spec.labels)) },
                subtitle = if (spec.labels) "Names with the icons" else "Icons only. Names stay in the menu",
                trailing = { MiniSwitch(spec.labels) },
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_label),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(LocalSurface.current.content),
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/** "Columns" with a minus and a plus button: Auto, then 1 up to [maxColumns]. */
@Composable
private fun ColumnStepperRow(
    surface: GridSurface,
    columns: Int?,
    auto: Int?,
    maxColumns: Int,
    onColumns: (Int?) -> Unit,
) {
    val value = when {
        columns != null -> columns.coerceAtMost(maxColumns).toString()
        auto != null -> "Auto ($auto)"
        else -> "Auto"
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_apps),
            contentDescription = null,
            colorFilter = ColorFilter.tint(LocalSurface.current.content),
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = "Columns",
            modifier = Modifier.weight(1f),
            color = LocalSurface.current.content,
            style = MaterialTheme.typography.bodyLarge,
        )
        StepButton("−", "Fewer columns, ${surface.label}", enabled = columns != null) {
            onColumns(GridSize.step(columns, up = false, max = maxColumns))
        }
        Text(
            text = value,
            modifier = Modifier.widthIn(min = 72.dp).padding(horizontal = 4.dp),
            color = LocalSurface.current.content,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
        StepButton("+", "More columns, ${surface.label}", enabled = (columns ?: 0) < maxColumns) {
            onColumns(GridSize.step(columns, up = true, max = maxColumns))
        }
    }
}

/** A setting with a minus and a plus button around its [value], like [ColumnStepperRow]. */
@Composable
private fun StepperRow(
    icon: Int,
    title: String,
    subtitle: String?,
    value: String,
    lessDescription: String,
    moreDescription: String,
    lessEnabled: Boolean,
    moreEnabled: Boolean,
    onLess: () -> Unit,
    onMore: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            colorFilter = ColorFilter.tint(LocalSurface.current.content),
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(text = title, color = LocalSurface.current.content, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(text = subtitle, color = LocalSurface.current.contentMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
        StepButton("−", lessDescription, enabled = lessEnabled, onClick = onLess)
        Text(
            text = value,
            modifier = Modifier.widthIn(min = 72.dp).padding(horizontal = 4.dp),
            color = LocalSurface.current.content,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
        StepButton("+", moreDescription, enabled = moreEnabled, onClick = onMore)
    }
}

@Composable
private fun StepButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(LocalSurface.current.control)
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            color = LocalSurface.current.content,
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

/** Small swatch of a surface style. */
@Composable
private fun SurfacePreview(style: SurfaceStyle) {
    val palette = rememberSurfacePalette(style)
    val shape = RoundedCornerShape(9.dp)
    Box(
        Modifier
            .size(DialogOptionIconSize)
            .clip(shape)
            .background(LocalSurface.current.control)
            .padding(3.dp)
            .clip(RoundedCornerShape(6.dp))
            .surfaceFill(palette, RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(width = 16.dp, height = 3.dp).clip(CircleShape).background(palette.content.copy(alpha = 0.8f)))
    }
}

/** Dark, translucent, rounded dialog that matches the launcher's look. */
@Composable
internal fun SettingsDialogFrame(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val surface = LocalSurface.current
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
                text = title,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                color = surface.content,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
            )
            Column(
                Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
internal fun DialogOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
    unavailableReason: String? = null,
    subtitle: String? = null,
    leading: @Composable () -> Unit,
) {
    val unavailable = unavailableReason != null
    val rowShape = RoundedCornerShape(CardCornerRadius)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .then(if (selected) Modifier.background(LocalSurface.current.selected) else Modifier)
            .clickable(enabled = !unavailable, onClick = onClick)
            .alpha(if (unavailable) 0.4f else 1f)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
            text = label,
            modifier = Modifier.fillMaxWidth(),
            color = LocalSurface.current.content,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                textDecoration = if (unavailable) TextDecoration.LineThrough else null,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle != null && !unavailable) {
            Text(
                text = subtitle,
                modifier = Modifier.fillMaxWidth(),
                color = LocalSurface.current.contentMuted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (unavailable) {
            Text(
                text = SettingAvailability.DISABLED_PREFIX + ". " + unavailableReason,
                modifier = Modifier.fillMaxWidth(),
                color = LocalSurface.current.contentMuted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        }
        if (trailing != null) {
            trailing()
        } else if (selected) {
            Image(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = "Selected",
                colorFilter = ColorFilter.tint(LocalSurface.current.content),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
internal fun DialogNote(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        color = LocalSurface.current.contentMuted,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** Small filled preview of a shape. */
@Composable
private fun ShapePreview(shape: IconShape) {
    val content = LocalSurface.current.content
    Box(Modifier.size(DialogOptionIconSize), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(DialogOptionIconSize)) {
            val side = size.minDimension * 0.86f
            val path = iconShapePath(if (shape == IconShape.System) IconShape.RoundedSquare else shape, side, seed = 0)
                .asComposePath()
            val inset = (size.minDimension - side) / 2f
            translate(inset, inset) {
                drawPath(path, content.copy(alpha = if (shape == IconShape.System) 0.55f else 0.92f))
            }
        }
    }
}

/** Asks before clearing the launch history. Favorites, tags and custom names are kept. */
@Composable
fun ResetHistoryDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    LauncherDialog(onDismiss) {
        DialogTitle("Reset history?")
        Text(
            text = "This clears the list of recent apps, contacts and shortcuts on the History page. " +
                "Your favorites, tags and custom names are kept.",
            modifier = Modifier.padding(horizontal = 24.dp),
            color = LocalSurface.current.contentMuted,
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, LocalHandedness.current.horizontalAlignment),
        ) {
            PillButton("Cancel", onDismiss)
            PillButton("Reset", onConfirm, primary = true)
        }
    }
}

/** Asks before a factory reset, which erases everything the app has stored. */
@Composable
fun FactoryResetDialog(onConfirm: () -> Unit, onDismiss: () -> Unit, forgotPinHint: String? = null) {
    LauncherDialog(onDismiss) {
        DialogTitle("Factory reset?")
        Text(
            text = "This erases all customization and data: settings, history, favorites, tags, " +
                "renames, links, launcher defaults and search apps. Arcessa restarts as if it was just installed. " +
                "This can't be undone.",
            modifier = Modifier.padding(horizontal = 24.dp),
            color = LocalSurface.current.contentMuted,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (forgotPinHint != null) {
            Text(
                text = forgotPinHint,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                color = LocalSurface.current.contentMuted,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, LocalHandedness.current.horizontalAlignment),
        ) {
            PillButton("Cancel", onDismiss)
            PillButton("Reset", onConfirm, destructive = true)
        }
    }
}
