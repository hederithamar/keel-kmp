package dev.keel.foundation.auth

import kotlin.test.Test
import kotlin.test.assertEquals

/** The sign-in message shrinks when the sheet takes room from it, and disappears if it reaches the top. */
class MessageScaleTest {
    @Test
    fun fullWhileItFits() {
        assertEquals(1f, messageScale(roomPx = 500f, messagePx = 200f))
        assertEquals(1f, messageScale(roomPx = 200f, messagePx = 200f))
    }

    @Test
    fun shrinksWithTheRoomLeft() {
        assertEquals(0.5f, messageScale(roomPx = 100f, messagePx = 200f))
    }

    @Test
    fun disappearsIfTheSheetReachesTheTop() {
        assertEquals(0f, messageScale(roomPx = -40f, messagePx = 200f))
    }

    @Test
    fun fullBeforeMeasuring() {
        assertEquals(1f, messageScale(roomPx = 0f, messagePx = 0f))
    }
}
