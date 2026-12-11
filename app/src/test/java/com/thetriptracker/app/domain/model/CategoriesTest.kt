package com.thetriptracker.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoriesTest {

    private fun custom(name: String, color: String, icon: String) = Category("id-$name", name, color, icon, custom = true)

    @Test
    fun `six defaults, and an unknown id shows as Other`() {
        assertEquals(listOf("Fuel", "Food", "Stay", "Fun", "Transport", "Other"), Categories.DEFAULTS.map { it.name })
        val unknown = Categories.find("abc", Categories.DEFAULTS)
        assertEquals("Other", unknown.name)
        assertEquals("abc", unknown.id)
    }

    @Test
    fun `used colours and icons are not offered again`() {
        val existing = listOf(custom("Gifts", "cyan", "gift"))
        assertEquals(listOf("green", "brown", "lime", "violet", "slate"), Categories.freeColors(existing))
        assertFalse("gift" in Categories.freeIcons(existing))
        assertEquals(9, Categories.freeIcons(existing).size)
    }

    @Test
    fun `at most one custom category per colour`() {
        val full = Categories.CUSTOM_COLORS.mapIndexed { i, c -> custom("C$i", c, Categories.CUSTOM_ICONS[i]) }
        assertFalse(Categories.canAddMore(full))
        assertTrue(Categories.canAddMore(full.drop(1)))
    }

    @Test
    fun `names are cleaned, short and new (same checks as the server)`() {
        val existing = listOf(custom("Gifts", "cyan", "gift"))
        assertEquals("Shopping trips", Categories.cleanName("  Shopping   trips "))
        assertNull(Categories.nameProblem("Shopping", existing))
        assertEquals("Give the category a name.", Categories.nameProblem("   ", existing))
        assertEquals("Keep the name under 20 characters.", Categories.nameProblem("x".repeat(21), existing))
        assertEquals("There is already a category with that name.", Categories.nameProblem("food", existing))
        assertEquals("There is already a category with that name.", Categories.nameProblem("GIFTS", existing))
    }
}
