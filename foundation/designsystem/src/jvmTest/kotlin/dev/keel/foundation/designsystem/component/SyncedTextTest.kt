package dev.keel.foundation.designsystem.component

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlin.test.Test
import kotlin.test.assertEquals

/** What happened on iOS: the text came back late from the ViewModel and was typed backwards or lost letters. */
class SyncedTextTest {

    private fun typing(): Pair<SyncedText, MutableList<String>> {
        val sent = mutableListOf<String>()
        return SyncedText("") { { sent += it } } to sent
    }

    @Test
    fun aTextThatComesBackLateDoesNotMoveTheCursor() {
        val (text, sent) = typing()
        text.update(TextFieldValue("S", TextRange(1)))
        text.update(TextFieldValue("Su", TextRange(2)))
        // The ViewModel still has the first letter: the field does not go back to it.
        text.sync("S")
        assertEquals("Su", text.field.text)
        assertEquals(TextRange(2), text.field.selection)
        text.update(TextFieldValue("Sub", TextRange(3)))
        text.sync("Sub")
        assertEquals("Sub", text.field.text)
        assertEquals(listOf("S", "Su", "Sub"), sent)
    }

    @Test
    fun whatChangesFromOutsideIsTakenWithTheCursorAtTheEnd() {
        val (text, _) = typing()
        text.update(TextFieldValue("What", TextRange(4)))
        // Picking a suggestion (or clearing with ×): another text the field did not send.
        text.sync("What size is best")
        assertEquals("What size is best", text.field.text)
        assertEquals(TextRange(17), text.field.selection)
        text.sync("")
        assertEquals("", text.field.text)
    }

    @Test
    fun movingTheCursorSendsNothing() {
        val (text, sent) = typing()
        text.update(TextFieldValue("Test", TextRange(4)))
        text.update(TextFieldValue("Test", TextRange(1)))
        assertEquals(listOf("Test"), sent)
        assertEquals(TextRange(1), text.field.selection)
    }

    @Test
    fun anAlreadySeenTextArrivingAgainDoesNotEraseTheLastLetter() {
        val (text, _) = typing()
        text.update(TextFieldValue("C", TextRange(1)))
        text.sync("C")
        text.update(TextFieldValue("Ca", TextRange(2)))
        // It recomposes because of the new letter and the ViewModel still has "C", which had already arrived.
        text.sync("C")
        assertEquals("Ca", text.field.text)
        text.update(TextFieldValue("Can", TextRange(3)))
        text.sync("Ca")
        text.sync("Ca")
        assertEquals("Can", text.field.text)
        text.sync("Can")
        assertEquals("Can", text.field.text)
    }
}
