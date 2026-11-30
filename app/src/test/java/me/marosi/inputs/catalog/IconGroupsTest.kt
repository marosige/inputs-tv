package me.marosi.inputs.catalog

import me.marosi.inputs.model.Glyph
import org.junit.Assert.assertEquals
import org.junit.Test

class IconGroupsTest {

    private val groups = DeviceCatalog.iconGroups.toMap()

    @Test
    fun `every icon is listed exactly once`() {
        val listed = DeviceCatalog.iconGroups.flatMap { it.second }
        assertEquals(Glyph.entries.size, listed.size)
        assertEquals(Glyph.entries.toSet(), listed.toSet())
    }

    @Test
    fun `controllers have their own section in brand order`() {
        assertEquals(
            listOf(Glyph.GAMEPAD_SYMMETRIC, Glyph.GAMEPAD, Glyph.GAMEPAD_TABLET, Glyph.GAMEPAD_CLASSIC),
            groups[IconGroup.CONTROLLERS],
        )
    }

    @Test
    fun `consoles start with PlayStation and keep brands together`() {
        val consoles = groups.getValue(IconGroup.CONSOLES)
        assertEquals(Glyph.CONSOLE_TOWER, consoles.first())
        assertEquals(listOf(Glyph.CONSOLE_BOX, Glyph.CONSOLE_COMPACT), consoles.subList(5, 7))
    }
}
