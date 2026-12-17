package dev.keel.foundation.designsystem.component

import androidx.compose.ui.graphics.Color
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ColorFamiliesTest {
    private val brick = ColorFamily("brick", Color(0xFF5A1E14), Color(0xFF9C3A26), Color(0xFFFFD39A))

    @AfterTest
    fun clear() = ColorFamilies.reset()

    @Test
    fun anUnknownKeyGetsTheNeutralOne() {
        assertEquals("slate", ColorFamilies.of("nobody").key)
        assertEquals("slate", ColorFamilies.of(null).key)
        assertEquals("teal", ColorFamilies.Teal.key)
    }

    @Test
    fun aProjectsFamiliesWinAlsoForTheBaseKeys() {
        ColorFamilies.install { key, format -> when {
            key == "teal" -> brick
            key == "orders" && format == "list" -> brick
            else -> null
        } }
        assertEquals(brick, ColorFamilies.Teal)
        assertEquals(brick, ColorFamilies.of("orders", "list"))
        assertEquals("amber", ColorFamilies.Amber.key)
    }

    @Test
    fun aColorsOnlyFamilyHasNoBandAndComparesByValue() {
        assertFalse(brick.hasBand)
        assertEquals(brick, ColorFamily("brick", Color(0xFF5A1E14), Color(0xFF9C3A26), Color(0xFFFFD39A)))
    }
}
