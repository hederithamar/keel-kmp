package dev.keel.foundation.designsystem.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import kotlin.math.roundToInt

/**
 * What the open screen has fixed at the bottom (the hub's floating search, the "Previous / Next" buttons of a
 * walkthrough): how much height it takes, from its top edge to the window's edge. What the app puts over any screen
 * (the now-playing bar) sits just above that; with nothing at the bottom, it sits against the edge.
 */
object BottomSpace {
    private val held = mutableStateMapOf<Any, Int>()

    /** The largest height that what is on screen takes at the bottom, in px (0 if there is nothing). */
    val px: Int get() = held.values.maxOrNull() ?: 0

    internal fun hold(key: Any, px: Int) {
        if (held[key] != px) held[key] = px
    }

    internal fun release(key: Any) {
        held.remove(key)
    }
}

/** Marks a fixed footer of the screen for [BottomSpace]: it counts while on screen and stops counting when it leaves. */
@Composable
fun Modifier.holdsBottomSpace(): Modifier {
    val key = remember { Any() }
    DisposableEffect(key) { onDispose { BottomSpace.release(key) } }
    return onGloballyPositioned { c ->
        val window = c.findRootCoordinates().size.height
        BottomSpace.hold(key, (window - c.positionInRoot().y).roundToInt().coerceAtLeast(0))
    }
}
