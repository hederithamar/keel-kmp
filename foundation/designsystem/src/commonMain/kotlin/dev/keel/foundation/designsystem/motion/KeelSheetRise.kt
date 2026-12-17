package dev.keel.foundation.designsystem.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import dev.keel.foundation.designsystem.theme.KeelTheme

/**
 * A sheet that is painted in its own dialog route (like "Your branches") and cannot be `KeelSheet`: it rises and lowers
 * the same as it does. It rises from the bottom of the screen on appearing and [hide] lowers it
 * before closing it. Reduced: fade; off: it appears and goes without moving.
 */
@Stable
class KeelSheetRise internal constructor(private val progress: Animatable<Float, AnimationVector1D>, private val motion: KeelMotion) {
    /** How far it has risen (0 at the bottom, 1 in place): the dark background follows it. */
    val shown: Float get() = progress.value

    internal val moves: Boolean get() = motion.moves

    /** Lowers it (with the same duration it rose with) and then returns: that is where the route closes. */
    suspend fun hide() {
        progress.animateTo(0f, motion.tween(MotionDurations.MEDIUM, MotionEasing.Exit))
    }
}

/** The sheet's rise where it is called: it starts on appearing. */
@Composable
fun rememberSheetRise(): KeelSheetRise {
    val motion = KeelTheme.motion
    val progress = remember { Animatable(if (motion.animates) 0f else 1f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, motion.tween(MotionDurations.MEDIUM, MotionEasing.Enter)) }
    return remember(progress, motion) { KeelSheetRise(progress, motion) }
}

/** The sheet's panel follows [rise]: it rises from below its own height (with motion) or appears (reduced). */
fun Modifier.sheetRise(rise: KeelSheetRise): Modifier = graphicsLayer {
    if (rise.moves) translationY = (1f - rise.shown) * size.height else alpha = rise.shown
}
