package me.marosi.inputs.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import me.marosi.inputs.R
import me.marosi.inputs.catalog.DeviceCatalog
import me.marosi.inputs.catalog.DeviceCategory
import me.marosi.inputs.catalog.IconGroup
import me.marosi.inputs.catalog.IconPreset
import me.marosi.inputs.model.Appearance
import me.marosi.inputs.model.DeviceChoice
import me.marosi.inputs.model.HomeBackground
import me.marosi.inputs.model.Palette
import me.marosi.inputs.ui.LauncherState
import me.marosi.inputs.ui.LauncherViewModel
import me.marosi.inputs.ui.Screen
import me.marosi.inputs.ui.components.AvatarTile
import me.marosi.inputs.ui.components.SectionHeader
import me.marosi.inputs.ui.components.rememberFocusPlan
import me.marosi.inputs.ui.icons.LocalGlassAvatars
import me.marosi.inputs.ui.icons.SourceAvatar
import me.marosi.inputs.ui.theme.LauncherColors
import me.marosi.inputs.ui.theme.solidGradient

private const val KEY_AUTOMATIC = "automatic"

// region Grid scaffolding

@Composable
private fun GridScreen(
    title: String,
    description: String,
    preview: (@Composable () -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 56.dp, vertical = 40.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (preview != null) {
                preview()
                Spacer(Modifier.width(24.dp))
            }
            Column {
                Text(text = title, style = MaterialTheme.typography.headlineMedium, color = LauncherColors.TextPrimary)
                Text(text = description, style = MaterialTheme.typography.bodyLarge, color = LauncherColors.TextSecondary)
            }
        }
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TileGrid(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) { content() }
}

@Composable
private fun categoryName(category: DeviceCategory): String = stringResource(
    when (category) {
        DeviceCategory.CONSOLE -> R.string.category_console
        DeviceCategory.HANDHELD -> R.string.category_handheld
        DeviceCategory.STREAMING -> R.string.category_streaming
        DeviceCategory.TV_SERVICE -> R.string.category_tv_service
        DeviceCategory.MEDIA -> R.string.category_media
        DeviceCategory.AUDIO -> R.string.category_audio
        DeviceCategory.COMPUTER -> R.string.category_computer
        DeviceCategory.OTHER -> R.string.category_other
    },
)

@Composable
private fun iconGroupName(group: IconGroup): String = stringResource(
    when (group) {
        IconGroup.CONSOLES -> R.string.category_console
        IconGroup.CONTROLLERS -> R.string.category_controller
        IconGroup.HANDHELDS -> R.string.category_handheld
        IconGroup.STREAMING -> R.string.category_streaming
        IconGroup.TV_SERVICE -> R.string.category_tv_service
        IconGroup.MEDIA -> R.string.category_media
        IconGroup.AUDIO -> R.string.category_audio
        IconGroup.COMPUTERS -> R.string.category_computer
        IconGroup.OTHER -> R.string.category_other
    },
)

// endregion

// region Device picker

/**
 * Sets an input's name, icon and colour together from the device catalogue. "Automatic" goes back to
 * what the TV detected. The separate name, icon and colour settings fine-tune the result.
 */
@Composable
fun DevicePickerScreen(vm: LauncherViewModel, state: LauncherState, id: String) {
    // The input can disappear while this is open (for example when demo mode is turned off).
    val source = state.source(id) ?: return
    val presets = DeviceCatalog.presets
    val selectedKey = when (val choice = DeviceChoice.of(source, state.settings.override(id), presets)) {
        DeviceChoice.Automatic -> KEY_AUTOMATIC
        is DeviceChoice.Preset -> choice.preset.id
        DeviceChoice.Custom -> null
    }
    val keys = listOf(KEY_AUTOMATIC) + presets.map { it.id }
    val plan = rememberFocusPlan(Screen.DevicePicker(id).key, vm.focusMemory, keys, fallback = selectedKey)
    val tileSize = 72.dp
    val labelWidth = 128.dp
    val labelStyle = MaterialTheme.typography.bodyMedium

    fun pick(preset: IconPreset?) {
        vm.applyDevice(source, preset)
        vm.back()
    }

    GridScreen(
        title = stringResource(R.string.devices_title_for, source.name),
        description = stringResource(R.string.devices_description),
        preview = { SourceAvatar(source.appearance, source.name, 72.dp) },
    ) {
        SectionHeader(stringResource(R.string.automatic))
        TileGrid {
            AvatarTile(
                appearance = source.detectedAppearance,
                name = source.detectedName,
                avatarSize = tileSize,
                label = source.detectedName,
                labelWidth = labelWidth,
                labelStyle = labelStyle,
                labelMaxLines = 2,
                selected = selectedKey == KEY_AUTOMATIC,
                onClick = { pick(null) },
                modifier = plan.item(KEY_AUTOMATIC),
            )
        }
        presets.groupBy { it.category }.forEach { (category, items) ->
            SectionHeader(categoryName(category))
            TileGrid {
                items.forEach { preset ->
                    AvatarTile(
                        appearance = Appearance(preset.glyph, preset.palette),
                        name = preset.suggestedName ?: source.name,
                        avatarSize = tileSize,
                        label = preset.name,
                        labelWidth = labelWidth,
                        labelStyle = labelStyle,
                        labelMaxLines = 2,
                        selected = preset.id == selectedKey,
                        onClick = { pick(preset) },
                        modifier = plan.item(preset.id),
                    )
                }
            }
        }
    }
}

// endregion

// region Icon picker

/** Changes only the picture of an input; its name and colour stay. */
@Composable
fun IconPickerScreen(vm: LauncherViewModel, state: LauncherState, id: String) {
    val source = state.source(id) ?: return
    val hasCustomGlyph = state.settings.override(id).glyph != null
    val selectedKey = if (hasCustomGlyph) source.appearance.glyph.name else KEY_AUTOMATIC
    val keys = listOf(KEY_AUTOMATIC) + DeviceCatalog.iconGroups.flatMap { (_, glyphs) -> glyphs.map { it.name } }
    val plan = rememberFocusPlan(Screen.IconPicker(id).key, vm.focusMemory, keys, fallback = selectedKey)
    val tileSize = 84.dp
    val palette = source.appearance.palette

    GridScreen(
        title = stringResource(R.string.icons_title_for, source.name),
        description = stringResource(R.string.icons_description),
        preview = { SourceAvatar(source.appearance, source.name, 72.dp) },
    ) {
        SectionHeader(stringResource(R.string.automatic))
        TileGrid {
            AvatarTile(
                appearance = Appearance(source.detectedAppearance.glyph, palette),
                name = source.name,
                avatarSize = tileSize,
                label = null,
                selected = selectedKey == KEY_AUTOMATIC,
                onClick = {
                    vm.setGlyph(id, null)
                    vm.back()
                },
                modifier = plan.item(KEY_AUTOMATIC),
            )
        }
        DeviceCatalog.iconGroups.forEach { (group, glyphs) ->
            SectionHeader(iconGroupName(group))
            TileGrid {
                glyphs.forEach { glyph ->
                    AvatarTile(
                        appearance = Appearance(glyph, palette),
                        name = source.name,
                        avatarSize = tileSize,
                        label = null,
                        selected = selectedKey == glyph.name,
                        onClick = {
                            vm.setGlyph(id, glyph.name)
                            vm.back()
                        },
                        modifier = plan.item(glyph.name),
                    )
                }
            }
        }
    }
}

// endregion

// region Colour picker

@Composable
fun ColorPickerScreen(vm: LauncherViewModel, state: LauncherState, id: String) {
    // Show the real colours here even when every icon is drawn as glass.
    CompositionLocalProvider(LocalGlassAvatars provides false) { ColorPickerContent(vm, state, id) }
}

@Composable
private fun ColorPickerContent(vm: LauncherViewModel, state: LauncherState, id: String) {
    val source = state.source(id) ?: return
    val hasCustomPalette = state.settings.override(id).palette != null
    val selectedKey = if (hasCustomPalette) source.appearance.palette.name else KEY_AUTOMATIC
    // Glass is a style for all icons at once (Settings › Glass icons), not a colour of its own.
    val palettes = Palette.entries.filter { it != Palette.GLASS }
    val keys = listOf(KEY_AUTOMATIC) + palettes.map { it.name }
    val plan = rememberFocusPlan(Screen.ColorPicker(id).key, vm.focusMemory, keys, fallback = selectedKey)
    val tileSize = 84.dp

    GridScreen(
        title = stringResource(R.string.colors_title_for, source.name),
        description = stringResource(R.string.colors_description),
        preview = { SourceAvatar(source.appearance, source.name, 72.dp) },
    ) {
        // Same layout as the icon picker: the detected colour on its own, then every colour.
        SectionHeader(stringResource(R.string.automatic))
        TileGrid {
            AvatarTile(
                appearance = Appearance(source.appearance.glyph, source.detectedAppearance.palette),
                name = source.name,
                avatarSize = tileSize,
                label = null,
                selected = selectedKey == KEY_AUTOMATIC,
                onClick = {
                    vm.setPalette(id, null)
                    vm.back()
                },
                modifier = plan.item(KEY_AUTOMATIC),
            )
        }
        SectionHeader(stringResource(R.string.all_colours))
        TileGrid {
            palettes.forEach { palette ->
                AvatarTile(
                    appearance = Appearance(source.appearance.glyph, palette),
                    name = source.name,
                    avatarSize = tileSize,
                    label = null,
                    selected = selectedKey == palette.name,
                    onClick = {
                        vm.setPalette(id, palette.name)
                        vm.back()
                    },
                    modifier = plan.item(palette.name),
                )
            }
        }
    }
}

// endregion

// region Plain colour picker

/** The hues of the plain colour grid, in degrees; one column each, after a column of greys. */
private val SOLID_HUES = listOf(0f, 25f, 45f, 90f, 140f, 170f, 195f, 215f, 240f, 265f, 290f, 320f)

/** Brightness of each row, darkest first; backgrounds this dark keep the white text readable. */
private val SOLID_VALUES = listOf(0.10f, 0.20f, 0.32f, 0.46f)

/** Every colour of the grid, row by row: a grey followed by the hues at the same brightness. */
internal fun solidColorGrid(): List<List<Long>> = SOLID_VALUES.map { value ->
    listOf(Color.hsv(0f, 0f, value * 0.8f).toArgbLong()) + SOLID_HUES.map { hue -> Color.hsv(hue, 0.7f, value).toArgbLong() }
}

private fun Color.toArgbLong(): Long = toArgb().toLong() and 0xFFFFFFFFL

/** A grid of plain colours, from near-black to medium, in every hue. Picking one selects it. */
@Composable
fun SolidColorPickerScreen(vm: LauncherViewModel, state: LauncherState) {
    val rows = remember { solidColorGrid() }
    val current = state.settings.solidColor
    val keys = rows.flatten().map { it.toString() }
    val selectedKey = current.toString().takeIf { it in keys }
    val plan = rememberFocusPlan(Screen.SolidColorPicker.key, vm.focusMemory, keys, fallback = selectedKey)
    val isSelected = state.settings.background == HomeBackground.SOLID_COLOR

    GridScreen(
        title = stringResource(R.string.bg_solid_custom),
        description = stringResource(R.string.bg_solid_description),
        preview = { SolidSwatch(current, 72.dp) },
    ) {
        Spacer(Modifier.height(16.dp))
        rows.forEach { row ->
            // 13 columns have to fit the width of a TV screen, so the tiles are small and tight.
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                row.forEach { color ->
                    val key = color.toString()
                    AvatarTile(
                        appearance = null,
                        name = "",
                        avatarSize = 46.dp,
                        label = null,
                        labelWidth = 58.dp,
                        selected = isSelected && color == current,
                        onClick = {
                            vm.updateSettings { it.copy(background = HomeBackground.SOLID_COLOR, solidColor = color) }
                            vm.back()
                        },
                        modifier = plan.item(key),
                        avatar = { SolidSwatch(color, 46.dp) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SolidSwatch(color: Long, size: Dp) {
    val (top, bottom) = solidGradient(Color(color))
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(top, bottom))),
    )
}

// endregion

// region Reorder

@Composable
fun ReorderScreen(vm: LauncherViewModel, state: LauncherState) {
    val sources = state.all
    var moving by remember { mutableStateOf<String?>(null) }
    val ids = sources.map { it.id }
    val plan = rememberFocusPlan(Screen.Reorder.key, vm.focusMemory, ids)

    // Keep the focus on the tile being carried after the list is re-ordered.
    LaunchedEffect(ids) { moving?.let(plan::focus) }
    BackHandler(enabled = moving != null) { moving = null }

    val count = sources.size
    val avatarSize = when {
        count <= 4 -> 120.dp
        count <= 6 -> 96.dp
        else -> 80.dp
    }
    val hidden = stringResource(R.string.source_hidden)

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.settings_reorder),
            style = MaterialTheme.typography.displaySmall,
            color = LauncherColors.TextPrimary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.settings_reorder_sub),
            style = MaterialTheme.typography.bodyLarge,
            color = LauncherColors.TextSecondary,
        )
        Spacer(Modifier.height(40.dp))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .widthIn(min = maxWidth)
                    .padding(horizontal = 48.dp, vertical = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(if (count <= 4) 32.dp else 16.dp, Alignment.CenterHorizontally),
            ) {
                sources.forEachIndexed { index, source ->
                    key(source.id) {
                        val isMoving = moving == source.id
                        val isOtherMoving = moving != null && !isMoving
                        val position = "${index + 1}"
                        AvatarTile(
                            appearance = source.appearance,
                            name = source.name,
                            avatarSize = avatarSize,
                            sublabel = when {
                                isMoving -> "◀  $position  ▶"
                                source.hidden -> "$position · $hidden"
                                else -> position
                            },
                            dimmed = source.hidden || isOtherMoving,
                            lifted = isMoving,
                            onClick = { moving = if (isMoving) null else source.id },
                            modifier = plan.item(source.id).onPreviewKeyEvent { event ->
                                val isKeyDown = event.type == KeyEventType.KeyDown
                                if (!isMoving || !isKeyDown) return@onPreviewKeyEvent false
                                when (event.key) {
                                    Key.DirectionLeft -> { vm.move(source.id, -1); true }
                                    Key.DirectionRight -> { vm.move(source.id, 1); true }
                                    Key.DirectionUp, Key.DirectionDown -> true
                                    else -> false
                                }
                            },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(if (moving == null) R.string.reorder_hint_idle else R.string.reorder_hint_moving),
            style = MaterialTheme.typography.bodyLarge,
            color = LauncherColors.TextTertiary,
            textAlign = TextAlign.Center,
        )
    }
}

// endregion
