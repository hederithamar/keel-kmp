package dev.keel.foundation.notifications

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DataMessagesTest {
    @Test
    fun recognizesTheContentSignal() {
        assertTrue(isContentSignal(mapOf("type" to "content", "release" to "2026.11.30.1")))
        assertTrue(isContentSignal(mapOf("type" to "content")))
    }

    @Test
    fun otherMessagesAreNotContentSignals() {
        assertFalse(isContentSignal(emptyMap()))
        assertFalse(isContentSignal(mapOf("title" to "Notice", "body" to "Hello")))
        assertFalse(isContentSignal(mapOf("type" to "notice")))
        assertFalse(isContentSignal(mapOf("type" to "Content")))
    }

    @Test
    fun anOrdinaryMessageTakesItsUsualPath() {
        assertFalse(handleDataMessage(mapOf("title" to "Notice")))
        assertTrue(handleDataMessage(mapOf("type" to "content")))
    }
}
