package dev.keel.foundation.designsystem

import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import dev.keel.foundation.designsystem.layout.draggedByHand
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The keyboard tucks away only when the person drags the list, not with inertia or a touch without movement. */
class HideKeyboardOnDragTest {
    @Test
    fun draggingTheListHidesTheKeyboard() {
        assertTrue(draggedByHand(-12f, NestedScrollSource.UserInput))
        assertTrue(draggedByHand(8f, NestedScrollSource.UserInput))
    }

    @Test
    fun aFlingOrATouchWithoutMovementDoesNot() {
        assertFalse(draggedByHand(-12f, NestedScrollSource.SideEffect))
        assertFalse(draggedByHand(0f, NestedScrollSource.UserInput))
    }
}
