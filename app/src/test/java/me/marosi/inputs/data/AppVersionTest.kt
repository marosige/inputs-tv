package me.marosi.inputs.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVersionTest {

    @Test
    fun `newer versions are compared number by number`() {
        assertTrue(AppVersion.isNewer("1.1", "1.0"))
        assertTrue(AppVersion.isNewer("v1.10", "1.9"))
        assertTrue(AppVersion.isNewer("2.0", "1.9.9"))
        assertTrue(AppVersion.isNewer("1.0.1", "1.0"))
    }

    @Test
    fun `the same or an older version is not an update`() {
        assertFalse(AppVersion.isNewer("v1.0", "1.0"))
        assertFalse(AppVersion.isNewer("1.0.0", "1.0"))
        assertFalse(AppVersion.isNewer("0.9", "1.0"))
        assertFalse(AppVersion.isNewer("1.1-beta", "1.1"))
    }

    @Test
    fun `reads the tag of the latest release`() {
        val json = """{"url":"https://api.github.com/x","tag_name": "v1.2.0","name":"Inputs 1.2"}"""
        assertEquals("v1.2.0", AppVersion.latestTag(json))
        assertNull(AppVersion.latestTag("""{"message":"Not Found"}"""))
    }
}
