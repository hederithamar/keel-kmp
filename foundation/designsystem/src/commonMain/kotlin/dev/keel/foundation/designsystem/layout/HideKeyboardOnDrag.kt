package dev.keel.foundation.designsystem.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

/**
 * For a list that lives next to a search field: when you drag it with your finger, the keyboard tucks away and the
 * full results show (like in system apps). The typed text stays; a scroll the app does by itself (back to the top)
 * does not hide it.
 */
@Composable
fun Modifier.hideKeyboardOnDrag(): Modifier {
    val keyboard = LocalSoftwareKeyboardController.current
    val connection = remember(keyboard) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (draggedByHand(available.y, source)) keyboard?.hide()
                return Offset.Zero
            }
        }
    }
    return nestedScroll(connection)
}

/** Was it moved by the person's finger (and not by inertia or the app)? */
internal fun draggedByHand(deltaY: Float, source: NestedScrollSource): Boolean = source == NestedScrollSource.UserInput && deltaY != 0f
