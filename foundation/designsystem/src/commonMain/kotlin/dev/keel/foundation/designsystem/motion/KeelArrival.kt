package dev.keel.foundation.designsystem.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/**
 * A section's arrival. The first time a section is seen in a
 * visit —when opening the screen or scrolling down to it—, its pieces arrive in order (the background, the title, the facts,
 * the actions) in a single gesture of [MotionDurations.ARRIVAL]:
 * - The card does not fade: it takes its skeleton's place as is and what is inside fills it (no blank instant).
 * - It is remembered: it does not repeat when scrolling down again or returning to the screen. What changes later (a number, a
 *   bar, "New") moves on its own, with its own piece.
 * - If the screen arrives with a transition (from the card or the arc), it waits for it to finish: one movement at a time.
 *   With [KeelBriskEntrances] (Home) it does not wait for it in full and lasts less.
 * - Reduced: fades only, shorter. Off: it has already arrived.
 *
 * Each piece asks for its step with [arrive] (or reads [of] to draw).
 */
@Stable
class KeelArrival internal constructor(private val progress: () -> Float, internal val moves: Boolean) {
    /** How much step [step] has arrived (0 to 1, with the entrance curve): each step starts a little after the previous one. */
    fun of(step: Int): Float {
        val start = step.coerceIn(0, LAST_STEP) * STEP_GAP
        val t = ((progress() - start) / STEP_SPAN).coerceIn(0f, 1f)
        return MotionEasing.Enter.transform(t)
    }

    internal companion object {
        /** The steps that are staggered; the ones after arrive with the last. */
        const val LAST_STEP = 5
        const val STEP_GAP = 0.1f
        const val STEP_SPAN = 1f - LAST_STEP * STEP_GAP

        /** It has already arrived (no animations, or in tests that do not look at it). */
        val Arrived = KeelArrival({ 1f }, moves = false)
    }
}

/** The arrival of the section where it is called (one per section: its pieces share the same gesture). */
@Composable
fun rememberArrival(): KeelArrival = rememberArrival(enabled = true, waitForNav = true)

/**
 * The arrival of a section that takes its skeleton's place (the server ones): if its screen showed the skeleton
 * because nothing was saved, its pieces fill it in order as soon as the information arrives, without waiting for the
 * transition (the skeleton already took the place: there is no empty instant). With the information already saved there was no
 * skeleton and it has already arrived: it enters whole, at once, with its section.
 */
@Composable
fun rememberArrivalAfterSkeleton(): KeelArrival = rememberArrival(enabled = skeletonWasShown(), waitForNav = false)

@Composable
private fun rememberArrival(enabled: Boolean, waitForNav: Boolean): KeelArrival {
    val motion = KeelTheme.motion
    var arrived by rememberSaveable { mutableStateOf(!motion.animates || !enabled) }
    val progress = remember { Animatable(if (arrived) 1f else 0f) }
    val settled = rememberNavSettled()
    LaunchedEffect(Unit) {
        if (arrived) return@LaunchedEffect
        // Brisk (Home, which is seen again often): it starts apart from the transition, like appearIn, instead of waiting for it.
        if (waitForNav && motion.brisk) { if (!settled()) delay(motion.entranceWaitMillis.toLong()) }
        else if (waitForNav) snapshotFlow { settled() }.first { it }
        val duration = if (motion.moves) motion.arrivalMillis else MotionDurations.MEDIUM
        progress.animateTo(1f, tween(duration, easing = LinearEasing))
        arrived = true
    }
    return remember(progress, motion) { KeelArrival({ progress.value }, motion.moves) }
}

/**
 * The piece arrives at step [step] of [arrival]: it appears and rises [rise] (with full motion), and if [scaleFrom] is
 * less than 1 it grows from that size. Layer only: it does not measure again.
 */
fun Modifier.arrive(arrival: KeelArrival, step: Int, rise: Dp = 10.dp, scaleFrom: Float = 1f): Modifier = graphicsLayer {
    val t = arrival.of(step)
    alpha = t
    if (arrival.moves) {
        translationY = (1f - t) * rise.toPx()
        if (scaleFrom < 1f) {
            val scale = scaleFrom + (1f - scaleFrom) * t
            scaleX = scale
            scaleY = scale
        }
    }
}
