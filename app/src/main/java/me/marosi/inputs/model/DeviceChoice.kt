package me.marosi.inputs.model

import me.marosi.inputs.catalog.IconPreset

/**
 * What an input is set to as a whole: what the TV detected, one of the catalogue devices (name, icon
 * and colour together), or a custom mix made with the separate name, icon and colour settings.
 */
sealed interface DeviceChoice {
    data object Automatic : DeviceChoice
    data class Preset(val preset: IconPreset) : DeviceChoice
    data object Custom : DeviceChoice

    companion object {
        fun of(source: ResolvedSource, override: SourceOverride, presets: List<IconPreset>): DeviceChoice {
            val isAutomatic = override.name == null && override.glyph == null && override.palette == null
            if (isAutomatic) return Automatic
            val sameLook = presets.filter { it.glyph == source.appearance.glyph && it.palette == source.appearance.palette }
            // Several devices share an icon (PlayStation 5 and 5 Pro), so the name decides between them.
            val sameName = sameLook.firstOrNull { it.suggestedName.equals(source.name, ignoreCase = true) }
            // Generic icons ("Favourite") don't come with a name, so any name fits them.
            val nameless = sameLook.firstOrNull { it.suggestedName == null }
            return (sameName ?: nameless)?.let(::Preset) ?: Custom
        }
    }
}

/**
 * Sets the name, icon and colour from [preset]. Only what differs from the detection is stored, so
 * picking the device the TV already detected is the same as going back to automatic. A preset
 * without a name (a generic icon) keeps the current name.
 */
fun SourceOverride.withPreset(preset: IconPreset, detectedName: String, detected: Appearance): SourceOverride {
    val presetName = preset.suggestedName
    val name = when {
        presetName == null -> name
        presetName.equals(detectedName, ignoreCase = true) -> null
        else -> presetName
    }
    return copy(
        name = name,
        glyph = preset.glyph.takeIf { it != detected.glyph }?.name,
        palette = preset.palette.takeIf { it != detected.palette }?.name,
    )
}

/** Back to what the TV detected; whether the input is shown on the home screen stays as it is. */
fun SourceOverride.automatic(): SourceOverride = copy(name = null, glyph = null, palette = null)
