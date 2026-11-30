package me.marosi.inputs.model

import me.marosi.inputs.catalog.DeviceCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeviceChoiceTest {

    private val ps5 = TvSource(id = "hw2", kind = SourceKind.HDMI, portLabel = "HDMI 2", deviceLabels = listOf("PS5"))
    private val presets = DeviceCatalog.presets
    private fun preset(id: String) = presets.first { it.id == id }

    private fun choiceAfter(override: SourceOverride): DeviceChoice {
        val settings = LauncherSettings().withOverride(ps5.id) { override }
        val resolved = SourceResolver.resolveOne(ps5, settings)
        return DeviceChoice.of(resolved, settings.override(ps5.id), presets)
    }

    private fun applied(presetId: String, start: SourceOverride = SourceOverride()): SourceOverride {
        val resolved = SourceResolver.resolveOne(ps5, LauncherSettings())
        return start.withPreset(preset(presetId), resolved.detectedName, resolved.detectedAppearance)
    }

    @Test
    fun `no customisation is automatic`() {
        assertEquals(DeviceChoice.Automatic, choiceAfter(SourceOverride(hidden = true)))
    }

    @Test
    fun `a picked device sets its name icon and colour and is shown as that device`() {
        val override = applied("xbox_series_x")

        assertEquals("Xbox Series X", override.name)
        assertEquals(DeviceChoice.Preset(preset("xbox_series_x")), choiceAfter(override))
    }

    @Test
    fun `devices sharing an icon are told apart by name`() {
        assertEquals(DeviceChoice.Preset(preset("ps5_pro")), choiceAfter(applied("ps5_pro")))
    }

    @Test
    fun `picking the detected device is the same as automatic`() {
        assertEquals(SourceOverride(), applied("ps5"))
    }

    @Test
    fun `a generic icon keeps the current name`() {
        val override = applied("generic_star", start = SourceOverride(name = "Living room"))

        assertEquals("Living room", override.name)
        assertEquals(DeviceChoice.Preset(preset("generic_star")), choiceAfter(override))
    }

    @Test
    fun `changing the name of a picked device makes it custom`() {
        val override = applied("xbox_series_x").copy(name = "Game room")

        assertEquals(DeviceChoice.Custom, choiceAfter(override))
    }

    @Test
    fun `automatic keeps the home screen visibility`() {
        val override = SourceOverride(name = "X", glyph = Glyph.STAR.name, palette = Palette.GOLD.name, hidden = true).automatic()

        assertEquals(SourceOverride(hidden = true), override)
        assertNull(override.name)
    }
}
