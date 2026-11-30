package me.marosi.inputs.data

import me.marosi.inputs.model.ClockFormat
import me.marosi.inputs.model.DEFAULT_SOLID_COLOR
import me.marosi.inputs.model.HomeBackground
import me.marosi.inputs.model.LauncherSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsJsonTest {

    private fun decode(json: String) = settingsJson.decodeFromString(LauncherSettings.serializer(), json)

    @Test
    fun `clock format survives a round trip`() {
        val settings = LauncherSettings(clockFormat = ClockFormat.H12)
        val json = settingsJson.encodeToString(LauncherSettings.serializer(), settings)
        assertEquals(ClockFormat.H12, decode(json).clockFormat)
    }

    @Test
    fun `settings saved before the clock option default to the system format`() {
        assertEquals(ClockFormat.SYSTEM, decode("""{"autoSelectEnabled":true}""").clockFormat)
    }

    @Test
    fun `an unknown clock format falls back to the system format`() {
        val settings = decode("""{"clockFormat":"H36","autoSelectSeconds":5}""")
        assertEquals(ClockFormat.SYSTEM, settings.clockFormat)
        assertEquals(5, settings.autoSelectSeconds)
    }

    @Test
    fun `settings saved before the background option get the input-color background`() {
        assertEquals(HomeBackground.INPUT_COLOR, decode("""{"autoSelectEnabled":true}""").background)
    }

    @Test
    fun `an unknown background falls back to the input-color background`() {
        assertEquals(HomeBackground.INPUT_COLOR, decode("""{"background":"CHECKERBOARD"}""").background)
    }

    @Test
    fun `the plain colour defaults to graphite`() {
        assertEquals(DEFAULT_SOLID_COLOR, decode("""{"background":"SOLID_COLOR"}""").solidColor)
    }
}
