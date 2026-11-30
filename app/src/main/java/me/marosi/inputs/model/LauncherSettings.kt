package me.marosi.inputs.model

import kotlinx.serialization.Serializable

/** User customisation of one source. `null` fields fall back to what the TV reports. */
@Serializable
data class SourceOverride(
    val name: String? = null,
    val glyph: String? = null,
    val palette: String? = null,
    val hidden: Boolean? = null,
) {
    val isEmpty: Boolean get() = this == SourceOverride()
}

/** How the clock on the home screen shows the time, or OFF for no clock. */
@Serializable
enum class ClockFormat { SYSTEM, H12, H24, OFF }

@Serializable
data class LauncherSettings(
    val overrides: Map<String, SourceOverride> = emptyMap(),
    val order: List<String> = emptyList(),
    val defaultSourceId: String? = null,
    val lastUsedSourceId: String? = null,
    val autoSelectEnabled: Boolean = false,
    val autoSelectSeconds: Int = DEFAULT_AUTO_SELECT_SECONDS,
    val autoSelectOnlyWhenConnected: Boolean = true,
    val showDisconnected: Boolean = true,
    val showTunerInputs: Boolean = false,
    val demoMode: Boolean = false,
    val interceptHomeButton: Boolean = true,
    val interceptSourceButton: Boolean = true,
    val showOnWake: Boolean = false,
    val replaceStockHome: Boolean = false,
    /** The user has read what the remote buttons (accessibility) service does and agreed to it. */
    val remoteButtonsConsent: Boolean = false,
    val clockFormat: ClockFormat = ClockFormat.SYSTEM,
    val background: HomeBackground = HomeBackground.INPUT_COLOR,
    /** A slight blur on photo backgrounds, so the inputs stand out. */
    val blurPhoto: Boolean = true,
    /** Every input's icon as see-through glass instead of its colour. */
    val glassIcons: Boolean = false,
    /** ARGB of the plain colour background. */
    val solidColor: Long = DEFAULT_SOLID_COLOR,
) {
    fun override(id: String): SourceOverride = overrides[id] ?: SourceOverride()

    fun withOverride(id: String, transform: (SourceOverride) -> SourceOverride): LauncherSettings {
        val updated = transform(override(id))
        val newOverrides = if (updated.isEmpty) overrides - id else overrides + (id to updated)
        return copy(overrides = newOverrides)
    }

    companion object {
        const val DEFAULT_AUTO_SELECT_SECONDS = 10
        val AUTO_SELECT_CHOICES = listOf(3, 5, 8, 10, 15, 20, 30, 45, 60)
    }
}
