package dev.keel.foundation.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/**
 * A field's text with its cursor, for fields that receive the text as a `String` from a ViewModel.
 *
 * Why: with `value: String`, if what was typed comes back an instant later (a `StateFlow` read on the next
 * frame), on iOS the field receives the earlier text again and puts the cursor at the start: each new letter lands before
 * the previous one and the text is typed backwards.
 *
 * Here the field is in charge while you type: what you typed stays immediately, with its cursor. Outside text is only taken if it is
 * a text the field did not send (clearing with ×, picking a suggestion, a ViewModel that trims it); then the cursor
 * goes to the end. A text the field already sent that arrives late does not bring it back. [SyncedText.update] is the `onValueChange`.
 */
internal class SyncedText(initial: String, private val send: () -> (String) -> Unit) {
    var field by mutableStateOf(TextFieldValue(initial, TextRange(initial.length)))
        private set

    /** What the field sent and that may not have come back yet. */
    private val sent = ArrayDeque<String>()

    fun update(next: TextFieldValue) {
        val changed = next.text != field.text
        field = next
        if (changed) {
            sent.addLast(next.text)
            if (sent.size > MAX_PENDING) sent.removeFirst()
            send()(next.text)
        }
    }

    /** The last text that came from outside. */
    private var seen = initial

    /**
     * What arrives from outside, on each composition. It only counts if it changed: it also recomposes because of what the field
     * writes, and in that composition the earlier text arrives again (already seen); taking it again erased the last
     * letter (on iOS, "Sample text" became "Sa pe tex").
     */
    fun sync(value: String) {
        if (value == seen) return
        seen = value
        val echo = sent.indexOf(value)
        when {
            // What the field sent, coming back: it is already there, and anything older than that will no longer arrive.
            echo >= 0 -> repeat(echo + 1) { sent.removeFirst() }
            value == field.text -> sent.clear()
            else -> {
                sent.clear()
                field = TextFieldValue(value, TextRange(value.length))
            }
        }
    }

    private companion object {
        const val MAX_PENDING = 64
    }
}

@Composable
internal fun rememberSyncedText(value: String, onValueChange: (String) -> Unit): SyncedText {
    val current by rememberUpdatedState(onValueChange)
    val synced = remember { SyncedText(value) { current } }
    synced.sync(value)
    return synced
}
