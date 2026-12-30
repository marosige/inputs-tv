package me.marosi.inputs.ui.settings

import android.content.Context
import android.net.ConnectivityManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import me.marosi.inputs.R
import me.marosi.inputs.catalog.DeviceCatalog
import me.marosi.inputs.data.DailyPhoto
import me.marosi.inputs.model.ClockFormat
import me.marosi.inputs.model.ConnectionState
import me.marosi.inputs.model.DEFAULT_SOLID_COLOR
import me.marosi.inputs.model.DeviceChoice
import me.marosi.inputs.model.HomeBackground
import me.marosi.inputs.model.LauncherSettings
import me.marosi.inputs.model.Palette
import me.marosi.inputs.model.PhotoSource
import me.marosi.inputs.model.ResolvedSource
import me.marosi.inputs.model.isPhoto
import me.marosi.inputs.model.photoSource
import me.marosi.inputs.ui.LauncherState
import me.marosi.inputs.ui.LauncherViewModel
import me.marosi.inputs.ui.RemoteButtonsStep
import me.marosi.inputs.ui.Screen
import me.marosi.inputs.ui.SettingsGuide
import me.marosi.inputs.ui.SystemStatus
import me.marosi.inputs.ui.components.CheckRow
import me.marosi.inputs.ui.components.FocusPlan
import me.marosi.inputs.ui.components.RowAvatar
import me.marosi.inputs.ui.components.SectionHeader
import me.marosi.inputs.ui.components.SettingsRow
import me.marosi.inputs.ui.components.ToggleRow
import me.marosi.inputs.ui.components.TwoPaneScreen
import me.marosi.inputs.ui.components.clockFormatter
import me.marosi.inputs.ui.components.rememberFocusPlan
import me.marosi.inputs.ui.home.PatternBackground
import me.marosi.inputs.ui.home.isPattern
import me.marosi.inputs.ui.icons.SourceAvatar
import me.marosi.inputs.ui.icons.bottomColor
import me.marosi.inputs.ui.icons.topColor
import me.marosi.inputs.ui.theme.LauncherColors
import me.marosi.inputs.ui.theme.brush
import me.marosi.inputs.ui.theme.solidGradient
import kotlinx.coroutines.delay
import java.net.Inet4Address
import java.util.Date

// region Main settings

/**
 * The top level: sources first, since editing them is what Settings is mostly for, then one row per
 * group of options, then the two shortcuts out to the TV itself.
 */
@Composable
fun SettingsScreen(vm: LauncherViewModel, state: LauncherState, system: SystemStatus) {
    val settings = state.settings
    val sourceKeys = state.all.map { "source:${it.id}" }
    val keys = sourceKeys + listOf("reorder", "auto", "disconnected", "tuner", "homebutton", "background", "glass", "clock") +
        (if (system.hasStockHome) listOf("tvhome") else emptyList()) + listOf("tvsettings", "demo", "version")
    val plan = rememberFocusPlan(Screen.Settings.key, vm.focusMemory, keys)
    val newerVersion by vm.newerVersion.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.checkForUpdate() }

    TwoPaneScreen(
        title = stringResource(R.string.settings_title),
        description = stringResource(R.string.settings_description),
        hero = { HeroIcon(Icons.Filled.Settings, Palette.GRAPHITE) },
    ) {
        SectionHeader(stringResource(R.string.section_sources))
        // The TV's own home screen isn't an input, so it doesn't count here.
        if (state.all.all { it.isTvHome }) {
            SettingsRow(
                title = stringResource(R.string.empty_title),
                subtitle = stringResource(R.string.empty_settings_hint),
                onClick = {},
                leading = { Icon(Icons.Filled.Warning, contentDescription = null) },
            )
        }
        state.all.forEach { source ->
            SettingsRow(
                title = source.name,
                subtitle = sourceSummary(source),
                showChevron = true,
                leading = { RowAvatar(source.appearance, source.name, dimmed = source.hidden) },
                onClick = { vm.navigate(Screen.SourceEdit(source.id)) },
                modifier = plan.item("source:${source.id}"),
            )
        }
        SettingsRow(
            title = stringResource(R.string.settings_reorder),
            subtitle = stringResource(R.string.settings_reorder_sub),
            showChevron = true,
            onClick = { vm.navigate(Screen.Reorder) },
            modifier = plan.item("reorder"),
        )
        val defaultSource = state.source(settings.defaultSourceId)
        val autoSummary = if (settings.autoSelectEnabled) {
            listOfNotNull(defaultSource?.name, stringResource(R.string.seconds_value, settings.autoSelectSeconds)).joinToString(" · ")
        } else {
            stringResource(R.string.off)
        }
        SettingsRow(
            title = stringResource(R.string.section_auto),
            value = autoSummary,
            showChevron = true,
            onClick = { vm.navigate(Screen.AutoSelect) },
            modifier = plan.item("auto"),
        )
        ToggleRow(
            title = stringResource(R.string.show_disconnected),
            subtitle = stringResource(R.string.show_disconnected_sub),
            checked = settings.showDisconnected,
            onCheckedChange = { checked -> vm.updateSettings { it.copy(showDisconnected = checked) } },
            modifier = plan.item("disconnected"),
        )
        ToggleRow(
            title = stringResource(R.string.show_tuner),
            subtitle = stringResource(R.string.show_tuner_sub),
            checked = settings.showTunerInputs,
            onCheckedChange = { checked -> vm.updateSettings { it.copy(showTunerInputs = checked) } },
            modifier = plan.item("tuner"),
        )

        SectionHeader(stringResource(R.string.section_options))
        val isHomeButtonSetUp = system.isDefaultHome || system.isHomeServiceEnabled
        SettingsRow(
            title = stringResource(R.string.home_button),
            value = stringResource(if (isHomeButtonSetUp) R.string.on else R.string.off),
            showChevron = true,
            onClick = { vm.navigate(Screen.HomeButton) },
            modifier = plan.item("homebutton"),
        )
        SettingsRow(
            title = stringResource(R.string.background),
            value = backgroundName(settings.background),
            showChevron = true,
            onClick = { vm.navigate(Screen.BackgroundPicker) },
            modifier = plan.item("background"),
        )
        ToggleRow(
            title = stringResource(R.string.glass_icons),
            subtitle = stringResource(R.string.glass_icons_sub),
            checked = settings.glassIcons,
            onCheckedChange = { checked -> vm.updateSettings { it.copy(glassIcons = checked) } },
            modifier = plan.item("glass"),
        )
        SettingsRow(
            title = stringResource(R.string.clock_format),
            value = clockFormatName(settings.clockFormat),
            showChevron = true,
            onClick = { vm.navigate(Screen.ClockPicker) },
            modifier = plan.item("clock"),
        )

        SectionHeader(stringResource(R.string.section_tv))
        if (system.hasStockHome) {
            SettingsRow(
                title = stringResource(R.string.action_show_tv_home),
                subtitle = stringResource(R.string.show_tv_home_sub),
                showChevron = true,
                onClick = { vm.openStockHome() },
                modifier = plan.item("tvhome"),
            )
        }
        SettingsRow(
            title = stringResource(R.string.action_tv_settings),
            subtitle = stringResource(R.string.tv_settings_sub),
            showChevron = true,
            onClick = { vm.openTvSettings() },
            modifier = plan.item("tvsettings"),
        )

        SectionHeader(stringResource(R.string.section_more))
        ToggleRow(
            title = stringResource(R.string.demo_mode),
            subtitle = stringResource(R.string.demo_mode_sub),
            checked = settings.demoMode,
            onCheckedChange = { checked -> vm.updateSettings { it.copy(demoMode = checked) } },
            modifier = plan.item("demo"),
        )
        SettingsRow(
            title = stringResource(R.string.version),
            subtitle = newerVersion?.let { stringResource(R.string.update_available, it) },
            value = vm.currentVersion,
            onClick = { if (newerVersion != null) vm.openUpdate() },
            modifier = plan.item("version"),
        )
    }
}

@Composable
fun AutoSelectScreen(vm: LauncherViewModel, state: LauncherState) {
    val settings = state.settings
    val defaultSource = state.source(settings.defaultSourceId)
    // The other options only apply while automatic switching is on; otherwise they're shown greyed out.
    val enabled = settings.autoSelectEnabled
    val keys = listOf("auto") + if (enabled) listOf("default", "delay", "connected") else emptyList()
    val plan = rememberFocusPlan(Screen.AutoSelect.key, vm.focusMemory, keys)

    TwoPaneScreen(
        title = stringResource(R.string.section_auto),
        description = stringResource(R.string.auto_enabled_sub),
        hero = { HeroIcon(Icons.Filled.PlayArrow, Palette.GRAPHITE) },
    ) {
        ToggleRow(
            title = stringResource(R.string.auto_enabled),
            checked = settings.autoSelectEnabled,
            onCheckedChange = { on -> vm.updateSettings { it.withAutoSelect(on, state) } },
            modifier = plan.item("auto"),
        )
        SettingsRow(
            title = stringResource(R.string.auto_default),
            value = defaultSource?.name ?: stringResource(R.string.none),
            showChevron = true,
            enabled = enabled,
            onClick = { vm.navigate(Screen.DefaultPicker) },
            modifier = plan.item("default"),
        )
        SettingsRow(
            title = stringResource(R.string.auto_delay),
            value = stringResource(R.string.seconds_value, settings.autoSelectSeconds),
            showChevron = true,
            enabled = enabled,
            onClick = { vm.navigate(Screen.DelayPicker) },
            modifier = plan.item("delay"),
        )
        ToggleRow(
            title = stringResource(R.string.auto_only_connected),
            subtitle = stringResource(R.string.auto_only_connected_sub),
            checked = settings.autoSelectOnlyWhenConnected,
            enabled = enabled,
            onCheckedChange = { checked -> vm.updateSettings { it.copy(autoSelectOnlyWhenConnected = checked) } },
            modifier = plan.item("connected"),
        )
    }
}

@Composable
fun BackgroundPickerScreen(vm: LauncherViewModel, state: LauncherState, photos: Map<PhotoSource, DailyPhoto>) {
    val current = state.settings.background
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    // Also when the connection comes back, so sources that never had a photo get one.
    LaunchedEffect(isOnline) { vm.loadPhotoPreviews() }
    // The default on its own, then the drawn scenes, then the photos (NASA last: its pictures suit a
    // TV the least often), then plain colours: a few ready ones and any other from a grid.
    val photoBackgrounds = listOf(
        HomeBackground.RANDOM_PHOTO,
        HomeBackground.BING_DAILY,
        HomeBackground.WIKIMEDIA_DAILY,
        HomeBackground.EARTH_VIEW_DAILY,
        HomeBackground.NASA_DAILY,
    )
    val sceneBackgrounds = listOf(HomeBackground.WAVES, HomeBackground.AURORA, HomeBackground.NEBULA, HomeBackground.SUNSET)
    val solidColor = state.settings.solidColor
    val isPresetColor = current == HomeBackground.SOLID_COLOR && PRESET_SOLID_COLORS.any { it.first == solidColor }
    val keys = listOf(HomeBackground.INPUT_COLOR.name) + sceneBackgrounds.map { it.name } +
        (if (isOnline) photoBackgrounds.map { it.name } else emptyList()) + "blur" +
        PRESET_SOLID_COLORS.map { "solid:${it.first}" } + "solid:custom"
    val fallbackKey = when {
        current != HomeBackground.SOLID_COLOR -> current.name
        isPresetColor -> "solid:$solidColor"
        else -> "solid:custom"
    }
    val plan = rememberFocusPlan(Screen.BackgroundPicker.key, vm.focusMemory, keys, fallback = fallbackKey)

    TwoPaneScreen(
        title = stringResource(R.string.background),
        description = stringResource(R.string.background_description),
        hero = { BackgroundSwatch(current, photos, solidColor, size = 150.dp) },
    ) {
        @Composable
        fun option(background: HomeBackground, enabled: Boolean = true) {
            CheckRow(
                enabled = enabled,
                title = backgroundName(background),
                subtitle = when (background) {
                    HomeBackground.INPUT_COLOR -> stringResource(R.string.bg_input_color_sub)
                    HomeBackground.RANDOM_PHOTO -> stringResource(R.string.bg_random_sub)
                    HomeBackground.BING_DAILY -> stringResource(R.string.bg_bing_sub)
                    HomeBackground.WIKIMEDIA_DAILY -> stringResource(R.string.bg_wikimedia_sub)
                    HomeBackground.NASA_DAILY -> stringResource(R.string.bg_photo_sub)
                    HomeBackground.EARTH_VIEW_DAILY -> stringResource(R.string.bg_earth_view_sub)
                    else -> null
                },
                checked = background == current,
                leading = { BackgroundSwatch(background, photos, solidColor, size = 36.dp) },
                onClick = {
                    vm.updateSettings { it.copy(background = background) }
                    vm.back()
                },
                modifier = plan.item(background.name),
            )
        }
        option(HomeBackground.INPUT_COLOR)
        SectionHeader(stringResource(R.string.background_scenes))
        sceneBackgrounds.forEach { option(it) }
        SectionHeader(stringResource(if (isOnline) R.string.background_photos else R.string.background_photos_offline))
        photoBackgrounds.forEach { option(it, enabled = isOnline) }
        ToggleRow(
            title = stringResource(R.string.blur_photo),
            subtitle = stringResource(R.string.blur_photo_sub),
            checked = state.settings.blurPhoto,
            onCheckedChange = { checked -> vm.updateSettings { it.copy(blurPhoto = checked) } },
            modifier = plan.item("blur"),
        )
        SectionHeader(stringResource(R.string.background_plain))
        PRESET_SOLID_COLORS.forEach { (color, name) ->
            CheckRow(
                title = stringResource(name),
                checked = current == HomeBackground.SOLID_COLOR && solidColor == color,
                leading = { BackgroundSwatch(HomeBackground.SOLID_COLOR, photos, color, size = 36.dp) },
                onClick = {
                    vm.updateSettings { it.copy(background = HomeBackground.SOLID_COLOR, solidColor = color) }
                    vm.back()
                },
                modifier = plan.item("solid:$color"),
            )
        }
        // Any other colour, from a grid. Picking one there selects it.
        SettingsRow(
            title = stringResource(R.string.bg_solid_custom),
            subtitle = stringResource(R.string.bg_solid_sub),
            showChevron = true,
            leading = {
                if (current == HomeBackground.SOLID_COLOR && !isPresetColor) {
                    BackgroundSwatch(HomeBackground.SOLID_COLOR, photos, solidColor, size = 36.dp)
                } else {
                    RainbowSwatch(36.dp)
                }
            },
            trailing = if (current == HomeBackground.SOLID_COLOR && !isPresetColor) {
                { _ -> Icon(Icons.Filled.Check, contentDescription = null, tint = LocalContentColor.current) }
            } else {
                null
            },
            onClick = { vm.navigate(Screen.SolidColorPicker) },
            modifier = plan.item("solid:custom"),
        )
    }
}

/** Ready-made plain colours, shown in the background list; any other comes from the grid. */
private val PRESET_SOLID_COLORS = listOf(
    DEFAULT_SOLID_COLOR to R.string.color_graphite,
    0xFF000000 to R.string.color_black,
    0xFF111B30 to R.string.color_midnight,
    0xFF0E2A33 to R.string.color_teal,
    0xFF0F2119 to R.string.color_forest,
    0xFF21142B to R.string.color_plum,
    0xFF2B1116 to R.string.color_wine,
    0xFF2E1D10 to R.string.color_bronze,
)

/** A swatch with every hue, for "any other colour". */
@Composable
private fun RainbowSwatch(size: Dp) {
    val shape = CircleShape
    Box(
        Modifier
            .size(size)
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
            .background(Brush.sweepGradient(listOf(Color(0xFFE5484D), Color(0xFFF5A623), Color(0xFF46A758), Color(0xFF0091FF), Color(0xFF8E4EC6), Color(0xFFE5484D)))),
    )
}

/** A round preview: the scene or gradient, or for a photo background its photo once it has loaded. */
@Composable
internal fun BackgroundSwatch(background: HomeBackground, photos: Map<PhotoSource, DailyPhoto>, solidColor: Long, size: Dp) {
    val shape = CircleShape
    val modifier = Modifier.size(size).clip(shape).border(1.dp, Color.White.copy(alpha = 0.18f), shape)
    // The random background shows no particular photo, so its swatch is just the icon.
    val photo = background.photoSource?.let(photos::get)
    if (photo != null) {
        Image(bitmap = photo.image, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    } else if (background.isPattern) {
        // The large preview moves like the real thing; the small ones in the list stay still.
        PatternBackground(background, modifier, animated = size >= 100.dp)
    } else {
        val brush = if (background == HomeBackground.SOLID_COLOR) {
            solidGradient(Color(solidColor)).let { (top, bottom) -> Brush.verticalGradient(listOf(top, bottom)) }
        } else {
            background.brush()
        }
        Box(modifier = modifier.background(brush), contentAlignment = Alignment.Center) {
            if (background == HomeBackground.INPUT_COLOR) {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.radialGradient(listOf(Palette.MIDNIGHT.topColor.copy(alpha = 0.55f), Color.Transparent)),
                    ),
                )
            }
            if (background == HomeBackground.RANDOM_PHOTO) {
                Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.45f))
            } else if (background.isPhoto) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.45f))
            }
        }
    }
}

@Composable
private fun backgroundName(background: HomeBackground): String = stringResource(
    when (background) {
        HomeBackground.INPUT_COLOR -> R.string.bg_input_color
        HomeBackground.RANDOM_PHOTO -> R.string.bg_random
        HomeBackground.BING_DAILY -> R.string.bg_bing
        HomeBackground.WIKIMEDIA_DAILY -> R.string.bg_wikimedia
        HomeBackground.NASA_DAILY -> R.string.bg_photo
        HomeBackground.EARTH_VIEW_DAILY -> R.string.bg_earth_view
        HomeBackground.SOLID_COLOR -> R.string.bg_solid
        HomeBackground.WAVES -> R.string.bg_waves
        HomeBackground.AURORA -> R.string.bg_aurora
        HomeBackground.NEBULA -> R.string.bg_nebula
        HomeBackground.SUNSET -> R.string.bg_sunset
    },
)

/** Turning auto-select on without a default picks the most sensible one, so it works right away. */
private fun LauncherSettings.withAutoSelect(enabled: Boolean, state: LauncherState): LauncherSettings {
    val hasDefault = state.home.any { it.id == defaultSourceId }
    if (!enabled || hasDefault) return copy(autoSelectEnabled = enabled)
    val lastUsed = state.home.firstOrNull { it.id == lastUsedSourceId }
    val firstConnected = state.home.firstOrNull { !it.isDisconnected }
    val suggested = lastUsed ?: firstConnected ?: state.home.firstOrNull()
    return copy(autoSelectEnabled = true, defaultSourceId = suggested?.id ?: defaultSourceId)
}

@Composable
private fun sourceSummary(source: ResolvedSource): String {
    val parts = buildList {
        if (source.isTvHome) {
            add(stringResource(R.string.tv_home_summary))
        } else {
            add(source.source.portLabel)
            add(statusText(source.connection))
        }
        if (source.hidden) add(stringResource(R.string.source_hidden))
    }
    return parts.filter { it.isNotBlank() }.distinct().joinToString(" · ")
}

@Composable
private fun statusText(connection: ConnectionState): String = stringResource(
    when (connection) {
        ConnectionState.CONNECTED -> R.string.status_connected
        ConnectionState.STANDBY -> R.string.status_standby
        ConnectionState.DISCONNECTED -> R.string.status_disconnected
        ConnectionState.UNKNOWN -> R.string.status_unknown
    },
)

// endregion

// region Source editor

@Composable
fun SourceEditScreen(vm: LauncherViewModel, state: LauncherState, id: String) {
    val source = state.source(id)
    if (source == null) {
        MissingSource()
        return
    }
    val keys = listOf("device", "show", "name", "icon") + (if (state.settings.glassIcons) emptyList() else listOf("color")) +
        (if (source.isTvHome) emptyList() else listOf("input", "detected", "reported", "status"))
    val plan = rememberFocusPlan("edit:$id", vm.focusMemory, keys)
    val automatic = stringResource(R.string.automatic)
    val custom = stringResource(R.string.custom)

    TwoPaneScreen(
        title = source.name,
        description = if (source.isTvHome) stringResource(R.string.tv_home_description) else source.portLabel,
        hero = { SourceAvatar(source.appearance, source.name, 150.dp, dimmed = source.isDisconnected) },
    ) {
        val override = state.settings.override(id)
        val device = when (val choice = DeviceChoice.of(source, override, DeviceCatalog.presets)) {
            DeviceChoice.Automatic -> automatic
            is DeviceChoice.Preset -> choice.preset.name
            DeviceChoice.Custom -> custom
        }
        // The one-step choice: name, icon and colour together. The rows under "Customise" fine-tune it.
        SettingsRow(
            title = stringResource(R.string.edit_device),
            value = device,
            showChevron = true,
            leading = { RowAvatar(source.appearance, source.name) },
            onClick = { vm.navigate(Screen.DevicePicker(id)) },
            modifier = plan.item("device"),
        )
        ToggleRow(
            title = stringResource(R.string.edit_show_on_home),
            checked = !source.hidden,
            onCheckedChange = { visible -> vm.setHidden(source, hidden = !visible) },
            modifier = plan.item("show"),
        )

        // No pictures here: the result is already shown on the left.
        SectionHeader(stringResource(R.string.section_customise))
        SettingsRow(
            title = stringResource(R.string.edit_name),
            subtitle = source.name,
            value = if (source.hasCustomName) custom else automatic,
            showChevron = true,
            onClick = { vm.navigate(Screen.Rename(id)) },
            modifier = plan.item("name"),
        )
        SettingsRow(
            title = stringResource(R.string.edit_icon),
            subtitle = glyphName(source),
            value = if (override.glyph != null) custom else automatic,
            showChevron = true,
            onClick = { vm.navigate(Screen.IconPicker(id)) },
            modifier = plan.item("icon"),
        )
        val hasCustomPalette = override.palette != null
        // Glass icons replace every colour, so the colour can't be changed while they're on.
        val glass = state.settings.glassIcons
        SettingsRow(
            title = stringResource(R.string.edit_color),
            subtitle = if (glass) stringResource(R.string.glass_icons_on) else paletteName(source.appearance.palette),
            value = if (glass) stringResource(R.string.palette_glass) else if (hasCustomPalette) custom else automatic,
            showChevron = !glass,
            enabled = !glass,
            onClick = { vm.navigate(Screen.ColorPicker(id)) },
            modifier = plan.item("color"),
        )

        // The rest is about the connected device, which the TV's own home screen doesn't have.
        if (source.isTvHome) return@TwoPaneScreen
        SectionHeader(stringResource(R.string.section_info))
        SettingsRow(
            title = stringResource(R.string.edit_input),
            value = source.source.portLabel,
            onClick = {},
            modifier = plan.item("input"),
        )
        SettingsRow(
            title = stringResource(R.string.edit_detected),
            value = source.profile?.name ?: stringResource(R.string.not_recognised),
            onClick = {},
            modifier = plan.item("detected"),
        )
        val reported = (listOfNotNull(source.source.customLabel) + source.source.deviceLabels).distinct()
        if (reported.isNotEmpty()) {
            SettingsRow(
                title = stringResource(R.string.edit_reported),
                value = reported.joinToString(", "),
                onClick = {},
                modifier = plan.item("reported"),
            )
        }
        SettingsRow(
            title = stringResource(R.string.edit_status),
            value = statusText(source.connection),
            onClick = {},
            modifier = plan.item("status"),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.edit_hint),
            style = androidx.tv.material3.MaterialTheme.typography.bodyMedium,
            color = LauncherColors.TextTertiary,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    }
}

/**
 * The icon described by the device it is drawn for ("PlayStation 5"). Several devices share some
 * icons, so the input's own name wins when it is one of them.
 */
private fun glyphName(source: ResolvedSource): String {
    val sameGlyph = DeviceCatalog.presets.filter { it.glyph == source.appearance.glyph }
    val preset = sameGlyph.firstOrNull { it.name.equals(source.name, ignoreCase = true) } ?: sameGlyph.firstOrNull()
    return preset?.name ?: source.appearance.glyph.name.lowercase().replace('_', ' ').replaceFirstChar(Char::uppercase)
}

@Composable
internal fun paletteName(palette: Palette): String = stringResource(
    when (palette) {
        Palette.GRAPHITE -> R.string.palette_graphite
        Palette.MIDNIGHT -> R.string.palette_midnight
        Palette.OCEAN -> R.string.palette_ocean
        Palette.EMERALD -> R.string.palette_emerald
        Palette.CRIMSON -> R.string.palette_crimson
        Palette.STEEL -> R.string.palette_steel
        Palette.TANGERINE -> R.string.palette_tangerine
        Palette.VIOLET -> R.string.palette_violet
        Palette.MAGENTA -> R.string.palette_magenta
        Palette.TEAL -> R.string.palette_teal
        Palette.LIME -> R.string.palette_lime
        Palette.SKY -> R.string.palette_sky
        Palette.SILVER -> R.string.palette_silver
        Palette.SUNSET -> R.string.palette_sunset
        Palette.INDIGO -> R.string.palette_indigo
        Palette.GOLD -> R.string.palette_gold
        Palette.GLASS -> R.string.palette_glass
    },
)

@Composable
private fun MissingSource() {
    TwoPaneScreen(
        title = stringResource(R.string.edit_missing),
        hero = { HeroIcon(Icons.Filled.Warning, Palette.GRAPHITE) },
    ) {}
}

// endregion

// region Rename

@Composable
fun RenameScreen(vm: LauncherViewModel, state: LauncherState, id: String) {
    val source = state.source(id)
    if (source == null) {
        MissingSource()
        return
    }
    // Typing starts only on request, so the keyboard doesn't cover the suggestions straight away.
    var editing by remember { mutableStateOf(false) }
    if (editing) {
        NameEditor(vm, source, onCancel = { editing = false })
    } else {
        NameChoices(vm, source, onEdit = { editing = true })
    }
}

/** The current name, a way into typing a new one, and names to pick without typing. */
@Composable
private fun NameChoices(vm: LauncherViewModel, source: ResolvedSource, onEdit: () -> Unit) {
    val id = source.id
    val suggestions = buildList {
        add(source.detectedName)
        source.profile?.name?.let(::add)
        source.source.customLabel?.let(::add)
        addAll(source.source.deviceLabels)
        add(source.source.portLabel)
    }.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    val keys = listOf("edit") + suggestions.map { "suggestion:$it" }
    val plan = rememberFocusPlan("rename:$id", vm.focusMemory, keys)

    TwoPaneScreen(
        title = stringResource(R.string.rename_title),
        description = stringResource(R.string.rename_description),
        hero = { SourceAvatar(source.appearance, source.name, 150.dp) },
    ) {
        SettingsRow(
            title = stringResource(R.string.rename_edit),
            subtitle = source.name,
            showChevron = true,
            onClick = onEdit,
            modifier = plan.item("edit"),
        )
        SectionHeader(stringResource(R.string.rename_suggestions))
        suggestions.forEach { suggestion ->
            val isDetected = suggestion == source.detectedName
            SettingsRow(
                title = suggestion,
                value = nameOrigin(source, suggestion),
                onClick = {
                    vm.rename(id, if (isDetected) null else suggestion)
                    vm.back()
                },
                modifier = plan.item("suggestion:$suggestion"),
            )
        }
    }
}

/** Where a suggested name comes from, matching the rows under "Details" on the input's screen. */
@Composable
private fun nameOrigin(source: ResolvedSource, name: String): String? {
    fun same(other: String?) = other?.trim()?.equals(name, ignoreCase = true) == true
    return when {
        source.isTvHome -> null
        same(source.source.customLabel) -> stringResource(R.string.name_origin_tv)
        same(source.profile?.name) -> stringResource(R.string.name_origin_recognised)
        source.source.deviceLabels.any(::same) -> stringResource(R.string.name_origin_device)
        same(source.source.portLabel) -> stringResource(R.string.edit_input)
        else -> null
    }
}

/** Typing a name with the remote's keyboard. Back returns to the suggestions without saving. */
@Composable
private fun NameEditor(vm: LauncherViewModel, source: ResolvedSource, onCancel: () -> Unit) {
    BackHandler(onBack = onCancel)
    var text by remember {
        mutableStateOf(TextFieldValue(source.name, selection = TextRange(source.name.length)))
    }
    val save: () -> Unit = {
        val trimmed = text.text.trim()
        val isAutomatic = trimmed.isEmpty() || trimmed == source.detectedName
        vm.rename(source.id, if (isAutomatic) null else trimmed)
        vm.back()
    }
    val plan = rememberFocusPlan("rename-edit:${source.id}", vm.focusMemory, listOf("field", "save"))

    TwoPaneScreen(
        title = stringResource(R.string.rename_title),
        description = stringResource(R.string.rename_edit_description),
        hero = { SourceAvatar(source.appearance, text.text.ifBlank { source.detectedName }, 150.dp) },
    ) {
        NameField(
            value = text,
            onValueChange = { text = it },
            onDone = save,
            modifier = plan.item("field"),
        )
        Spacer(Modifier.height(8.dp))
        SettingsRow(title = stringResource(R.string.rename_save), onClick = save, modifier = plan.item("save"))
    }
}

@Composable
private fun NameField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val focusManager = LocalFocusManager.current
    val shape = RoundedCornerShape(14.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        // Compose only leaves a text field on D-pad events from physical devices; remotes that inject
        // through a virtual device (phone remote apps, adb) would otherwise be stuck in the field.
        modifier = modifier
            .fillMaxWidth()
            .onPreviewKeyEvent { event ->
                val isDownPress = event.key == Key.DirectionDown && event.type == KeyEventType.KeyDown
                if (isDownPress) focusManager.moveFocus(FocusDirection.Down) else false
            },
        singleLine = true,
        interactionSource = interactionSource,
        textStyle = TextStyle(color = LauncherColors.TextPrimary, fontSize = 22.sp),
        cursorBrush = SolidColor(LauncherColors.TextPrimary),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        decorationBox = { inner ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(Color.White.copy(alpha = if (focused) 0.16f else 0.08f))
                    .border(2.dp, if (focused) Color.White else Color.Transparent, shape)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) { inner() }
        },
    )
}

// endregion

// region Default source & delay

@Composable
fun DefaultPickerScreen(vm: LauncherViewModel, state: LauncherState) {
    val candidates = state.all.filter { !it.hidden }
    val current = state.settings.defaultSourceId?.takeIf { id -> candidates.any { it.id == id } }
    val keys = listOf("none") + candidates.map { it.id }
    val plan = rememberFocusPlan(Screen.DefaultPicker.key, vm.focusMemory, keys, fallback = current ?: "none")
    val heroSource = state.source(current)

    TwoPaneScreen(
        title = stringResource(R.string.auto_default),
        description = stringResource(R.string.default_description),
        hero = {
            if (heroSource != null) SourceAvatar(heroSource.appearance, heroSource.name, 150.dp)
            else HeroIcon(Icons.Filled.Home, Palette.GRAPHITE)
        },
    ) {
        CheckRow(
            title = stringResource(R.string.none),
            checked = current == null,
            onClick = {
                vm.setDefault(null)
                vm.back()
            },
            modifier = plan.item("none"),
        )
        candidates.forEach { source ->
            CheckRow(
                title = source.name,
                subtitle = source.portLabel,
                checked = source.id == current,
                leading = { RowAvatar(source.appearance, source.name) },
                onClick = {
                    vm.setDefault(source.id)
                    vm.back()
                },
                modifier = plan.item(source.id),
            )
        }
    }
}

@Composable
fun DelayPickerScreen(vm: LauncherViewModel, state: LauncherState) {
    val current = state.settings.autoSelectSeconds
    val choices = (LauncherSettings.AUTO_SELECT_CHOICES + current).distinct().sorted()
    val keys = choices.map { it.toString() }
    val plan = rememberFocusPlan(Screen.DelayPicker.key, vm.focusMemory, keys, fallback = current.toString())

    TwoPaneScreen(
        title = stringResource(R.string.auto_delay),
        description = stringResource(R.string.delay_description),
        hero = { HeroText(stringResource(R.string.seconds_value, current)) },
    ) {
        choices.forEach { seconds ->
            CheckRow(
                title = stringResource(R.string.seconds_value, seconds),
                checked = seconds == current,
                onClick = {
                    vm.updateSettings { it.copy(autoSelectSeconds = seconds) }
                    vm.back()
                },
                modifier = plan.item(seconds.toString()),
            )
        }
    }
}

@Composable
fun ClockPickerScreen(vm: LauncherViewModel, state: LauncherState) {
    val current = state.settings.clockFormat
    val keys = ClockFormat.entries.map { it.name }
    val plan = rememberFocusPlan(Screen.ClockPicker.key, vm.focusMemory, keys, fallback = current.name)
    val context = LocalContext.current
    // Ticks while the screen is open, so the examples always show the current time.
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            now = Date()
        }
    }

    TwoPaneScreen(
        title = stringResource(R.string.clock_format),
        description = stringResource(R.string.clock_description),
        hero = { HeroText(if (current == ClockFormat.OFF) "–" else clockFormatter(context, current).format(now), fontSize = 30.sp) },
    ) {
        ClockFormat.entries.forEach { format ->
            CheckRow(
                title = clockFormatName(format),
                subtitle = if (format == ClockFormat.OFF) null else clockFormatter(context, format).format(now),
                checked = format == current,
                onClick = {
                    vm.updateSettings { it.copy(clockFormat = format) }
                    vm.back()
                },
                modifier = plan.item(format.name),
            )
        }
    }
}

@Composable
private fun clockFormatName(format: ClockFormat): String = stringResource(
    when (format) {
        ClockFormat.SYSTEM -> R.string.clock_system
        ClockFormat.H12 -> R.string.clock_12h
        ClockFormat.H24 -> R.string.clock_24h
        ClockFormat.OFF -> R.string.clock_off
    },
)

// endregion

// region Home button

/**
 * What the accessibility service does, shown before any way of turning it on (Google Play's
 * prominent disclosure). Agreeing continues to the step the user picked; "Not now" goes back.
 */
@Composable
fun RemoteButtonsConsentScreen(vm: LauncherViewModel, next: RemoteButtonsStep) {
    val plan = rememberFocusPlan("consent", vm.focusMemory, listOf("agree", "decline"))
    TwoPaneScreen(
        title = stringResource(R.string.consent_title),
        description = stringResource(R.string.consent_description),
        hero = { HeroIcon(Icons.Filled.Home, Palette.GRAPHITE) },
    ) {
        listOf(
            R.string.consent_does_title to R.string.consent_does,
            R.string.consent_sees_title to R.string.consent_sees,
            R.string.consent_data_title to R.string.consent_data,
        ).forEach { (title, text) ->
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleMedium,
                color = LauncherColors.TextPrimary,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp),
            )
            Text(
                text = stringResource(text),
                style = MaterialTheme.typography.bodyLarge,
                color = LauncherColors.TextSecondary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        SettingsRow(
            title = stringResource(R.string.consent_agree),
            onClick = { vm.acceptRemoteButtonsConsent(next) },
            modifier = plan.item("agree"),
        )
        SettingsRow(
            title = stringResource(R.string.consent_decline),
            onClick = { vm.back() },
            modifier = plan.item("decline"),
        )
    }
}

@Composable
fun HomeButtonScreen(vm: LauncherViewModel, state: LauncherState, system: SystemStatus) {
    WithSettingsGuide(vm) { HomeButtonList(vm, state, system) }
}

/**
 * Shows [content], or while the app has a TV settings page open on top, what to do on that page.
 * Android TV slides settings in as a panel from the right, so the instructions sit on the left. Back
 * from the panel resumes the activity, which brings [content] back with its focus restored.
 */
@Composable
private fun WithSettingsGuide(vm: LauncherViewModel, content: @Composable () -> Unit) {
    val guide by vm.settingsGuide.collectAsStateWithLifecycle()
    when (guide) {
        null -> content()
        SettingsGuide.ACCESSIBILITY -> {
            val serviceName = stringResource(R.string.accessibility_label)
            SettingsGuidePane(
                icon = Icons.Filled.Home,
                title = stringResource(R.string.a11y_guide_title, serviceName),
                lines = numbered(
                    stringResource(R.string.a11y_guide_step_services),
                    stringResource(R.string.a11y_guide_step_select, serviceName),
                    stringResource(R.string.a11y_guide_step_confirm),
                    stringResource(R.string.a11y_guide_step_back),
                ),
                onBack = vm::closeSettingsGuide,
            )
        }
        SettingsGuide.ABOUT -> SettingsGuidePane(
            icon = Icons.Filled.Info,
            title = stringResource(R.string.dev_guide_title),
            lines = numbered(
                stringResource(R.string.dev_guide_step_build),
                stringResource(R.string.dev_guide_step_press),
                stringResource(R.string.dev_guide_step_done),
                stringResource(R.string.a11y_guide_step_back),
            ),
            onBack = vm::closeSettingsGuide,
        )
        SettingsGuide.DEVELOPER -> SettingsGuidePane(
            icon = Icons.Filled.Build,
            title = stringResource(R.string.debug_guide_title),
            lines = numbered(
                stringResource(R.string.debug_guide_step_section),
                stringResource(R.string.debug_guide_step_turn_on),
                stringResource(R.string.debug_guide_step_confirm),
                stringResource(R.string.a11y_guide_step_back),
            ),
            onBack = vm::closeSettingsGuide,
        )
    }
}

private fun numbered(vararg steps: String): List<String> = steps.mapIndexed { index, step -> "${index + 1}. $step" }

@Composable
private fun SettingsGuidePane(icon: ImageVector, title: String, lines: List<String>, onBack: () -> Unit) {
    // Only reached if the settings page didn't open, since otherwise it takes the Back press itself.
    BackHandler(onBack = onBack)
    Row(modifier = Modifier.fillMaxSize().padding(start = 96.dp)) {
        Column(
            modifier = Modifier.weight(0.55f).fillMaxHeight(),
            verticalArrangement = Arrangement.Center,
        ) {
            HeroIcon(icon, Palette.MIDNIGHT)
            Spacer(Modifier.height(32.dp))
            // Android dims everything behind the panel, so this uses pure white and larger text than usual.
            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
            )
            Spacer(Modifier.height(24.dp))
            lines.forEach { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }
        // Left empty: the settings panel slides in over this side.
        Spacer(Modifier.weight(0.45f))
    }
}

@Composable
private fun HomeButtonList(vm: LauncherViewModel, state: LauncherState, system: SystemStatus) {
    val settings = state.settings
    val needsService = !system.isHomeServiceEnabled
    // The toggles do nothing without the service, so they're shown disabled (and skipped by focus) until it's on.
    val serviceKeys = if (needsService) emptyList() else listOf("intercept", "inputs", "wake", "replace")
    val keys = listOf("defaulthome", "service") + serviceKeys + listOf("ai", "adb")
    val plan = rememberFocusPlan(Screen.HomeButton.key, vm.focusMemory, keys)
    val requiresService = stringResource(R.string.hb_requires_service)

    TwoPaneScreen(
        title = stringResource(R.string.home_button),
        description = stringResource(R.string.hb_description),
        hero = { HeroIcon(Icons.Filled.Home, Palette.GRAPHITE) },
    ) {
        SettingsRow(
            title = stringResource(R.string.hb_default_home),
            subtitle = stringResource(R.string.hb_default_home_sub),
            value = stringResource(if (system.isDefaultHome) R.string.hb_default_home_yes else R.string.hb_default_home_no),
            showChevron = true,
            onClick = { vm.openHomeAppSettings() },
            modifier = plan.item("defaulthome"),
        )
        SettingsRow(
            title = stringResource(R.string.hb_service),
            subtitle = stringResource(R.string.hb_service_sub),
            value = stringResource(if (system.isHomeServiceEnabled) R.string.on else R.string.off),
            showChevron = true,
            onClick = { vm.startRemoteButtonsSetup(RemoteButtonsStep.ACCESSIBILITY_SETTINGS) },
            modifier = plan.item("service"),
        )
        ToggleRow(
            title = stringResource(R.string.hb_intercept),
            subtitle = if (needsService) requiresService else stringResource(R.string.hb_intercept_sub),
            checked = settings.interceptHomeButton,
            onCheckedChange = { checked -> vm.updateSettings { it.copy(interceptHomeButton = checked) } },
            enabled = !needsService,
            modifier = plan.item("intercept"),
        )
        ToggleRow(
            title = stringResource(R.string.hb_inputs_key),
            subtitle = if (needsService) requiresService else stringResource(R.string.hb_inputs_key_sub),
            checked = settings.interceptSourceButton,
            onCheckedChange = { checked -> vm.updateSettings { it.copy(interceptSourceButton = checked) } },
            enabled = !needsService,
            modifier = plan.item("inputs"),
        )
        ToggleRow(
            title = stringResource(R.string.hb_wake),
            subtitle = if (needsService) requiresService else stringResource(R.string.hb_wake_sub),
            checked = settings.showOnWake,
            onCheckedChange = { checked -> vm.updateSettings { it.copy(showOnWake = checked) } },
            enabled = !needsService,
            modifier = plan.item("wake"),
        )
        ToggleRow(
            title = stringResource(R.string.hb_replace),
            subtitle = if (needsService) requiresService else stringResource(R.string.hb_replace_sub),
            checked = settings.replaceStockHome,
            onCheckedChange = { checked -> vm.updateSettings { it.copy(replaceStockHome = checked) } },
            enabled = !needsService,
            modifier = plan.item("replace"),
        )
        SectionHeader(stringResource(R.string.hb_adb_title))
        SettingsRow(
            title = stringResource(R.string.ai_setup),
            subtitle = stringResource(R.string.ai_setup_sub),
            showChevron = true,
            onClick = { vm.startRemoteButtonsSetup(RemoteButtonsStep.AI_SETUP) },
            modifier = plan.item("ai"),
        )
        SettingsRow(
            title = stringResource(R.string.adb_setup),
            subtitle = stringResource(R.string.adb_setup_sub),
            showChevron = true,
            onClick = { vm.startRemoteButtonsSetup(RemoteButtonsStep.TERMINAL_SETUP) },
            modifier = plan.item("adb"),
        )
    }
}

// endregion

// region AI setup

/**
 * Kept short so it's easy to type. docs/AI_SETUP.md, linked from the README, tells the assistant
 * what to run, so the message only needs the TV's address and where to look.
 */
private const val PROJECT_URL = "github.com/marosige/inputs-tv"

/**
 * Walks through letting an AI coding assistant on a computer set up the Home button over adb. The app
 * itself is already installed, since this screen is running.
 */
@Composable
fun AiSetupScreen(vm: LauncherViewModel) {
    WithSettingsGuide(vm) { AiSetupList(vm) }
}

@Composable
private fun AiSetupList(vm: LauncherViewModel) {
    val keys = listOf("about", "developer", "prompt", "allow")
    val plan = rememberFocusPlan(Screen.AiSetup.key, vm.focusMemory, keys)
    val ip = rememberTvIp()
    val prompt = stringResource(R.string.ai_step_prompt_text, ip, PROJECT_URL)

    TwoPaneScreen(
        title = stringResource(R.string.ai_setup),
        description = stringResource(R.string.adb_setup_description),
        hero = { HeroIcon(Icons.Filled.Star, Palette.GRAPHITE) },
    ) {
        DebuggingSteps(vm, plan)
        SettingsRow(
            title = stringResource(R.string.ai_step_prompt),
            subtitle = prompt,
            onClick = {},
            modifier = plan.item("prompt"),
        )
        SettingsRow(
            title = stringResource(R.string.ai_step_allow),
            subtitle = stringResource(R.string.ai_step_allow_sub),
            onClick = {},
            modifier = plan.item("allow"),
        )
    }
}

/** The same walkthrough for doing the adb steps yourself in a terminal. */
@Composable
fun AdbSetupScreen(vm: LauncherViewModel) {
    WithSettingsGuide(vm) { AdbSetupList(vm) }
}

@Composable
private fun AdbSetupList(vm: LauncherViewModel) {
    val keys = listOf("about", "developer", "connect", "service", "home")
    val plan = rememberFocusPlan(Screen.AdbSetup.key, vm.focusMemory, keys)
    val ip = rememberTvIp()

    TwoPaneScreen(
        title = stringResource(R.string.adb_setup),
        description = stringResource(R.string.adb_setup_description),
        hero = { HeroIcon(TerminalIcon, Palette.GRAPHITE) },
    ) {
        DebuggingSteps(vm, plan)
        SettingsRow(
            title = stringResource(R.string.adb_step_connect),
            subtitle = stringResource(R.string.adb_step_connect_sub, "adb connect $ip"),
            onClick = {},
            modifier = plan.item("connect"),
        )
        SettingsRow(
            title = stringResource(R.string.adb_step_service),
            subtitle = "adb shell settings put secure enabled_accessibility_services me.marosi.inputs/.service.HomeButtonService",
            onClick = {},
            modifier = plan.item("service"),
        )
        SettingsRow(
            title = stringResource(R.string.adb_step_home),
            subtitle = "adb shell cmd package set-home-activity me.marosi.inputs/.MainActivity",
            onClick = {},
            modifier = plan.item("home"),
        )
    }
}

/** A ">_" prompt, which the core Material icon set doesn't have. */
private val TerminalIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Terminal",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).addPath(
        pathData = PathBuilder().apply {
            moveTo(4.5f, 7f); lineTo(10f, 12f); lineTo(4.5f, 17f)
            moveTo(12.5f, 17.5f); lineTo(19.5f, 17.5f)
        }.nodes,
        fill = null,
        stroke = SolidColor(Color.White),
        strokeLineWidth = 2.4f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()
}

/** Steps 1 and 2 of both walkthroughs; each opens the matching TV settings screen. */
@Composable
private fun DebuggingSteps(vm: LauncherViewModel, plan: FocusPlan) {
    SettingsRow(
        title = stringResource(R.string.ai_step_about),
        subtitle = stringResource(R.string.ai_step_about_sub),
        showChevron = true,
        onClick = { vm.openAboutSettings() },
        modifier = plan.item("about"),
    )
    SettingsRow(
        title = stringResource(R.string.ai_step_developer),
        subtitle = stringResource(R.string.ai_step_developer_sub),
        showChevron = true,
        onClick = { vm.openDeveloperSettings() },
        modifier = plan.item("developer"),
    )
}

/** The TV's IP address, or a placeholder telling the user to look it up. */
@Composable
private fun rememberTvIp(): String {
    val context = LocalContext.current
    val ip = remember(context) { localIpAddress(context) }
    return ip ?: stringResource(R.string.ai_ip_unknown)
}

/** The TV's IPv4 address on its current network (Wi-Fi or Ethernet), for the assistant to connect to. */
private fun localIpAddress(context: Context): String? = runCatching {
    val connectivity = context.getSystemService(ConnectivityManager::class.java)
    val network = connectivity.activeNetwork ?: return@runCatching null
    connectivity.getLinkProperties(network)?.linkAddresses
        ?.map { it.address }
        ?.firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
        ?.hostAddress
}.getOrNull()

// endregion

// region Heroes

@Composable
internal fun HeroIcon(icon: ImageVector, palette: Palette) {
    Box(
        modifier = Modifier
            .size(150.dp)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(palette.topColor, palette.bottomColor))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(72.dp))
    }
}

@Composable
private fun HeroText(text: String, fontSize: TextUnit = 40.sp) {
    Box(
        modifier = Modifier
            .size(150.dp)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Palette.GRAPHITE.topColor, Palette.GRAPHITE.bottomColor))),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = Color.White, fontSize = fontSize)
    }
}

// endregion
