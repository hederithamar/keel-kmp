package dev.keel.foundation.designsystem.motion

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally

/**
 * The transition when navigating (used by `AppShell`'s navigation). Opening and going back are
 * told apart at a glance:
 *
 * - **Open:** the new screen comes in whole from the right, on top of the previous one, which shifts a little to the
 *   left and dims a little (it stays underneath).
 * - **Back:** the reverse; the top one leaves whole toward the right and uncovers the one below. With the back gesture
 *   (Android 14+ and iOS) it follows the finger: that is why its two halves last the same and are linear (halfway through the gesture, halfway
 *   through the transition).
 * - Hub **segments** ([segmentEnter]): they do not stack; like a carousel, the content
 *   comes in from the side you are heading to, pushing the previous one, and the top bar stays still (`keelSharedBounds`).
 *
 * It respects the motion level: with [MotionLevel.Reduced] only short fades and with [MotionLevel.Off] instant.
 */
object KeelNavTransitions {
    /** How much the one below shifts (fraction of the width): a little, so it is noticeable that it stays. */
    private const val BEHIND_SHIFT = 4

    /** How much the one below dims while another covers it. */
    private const val BEHIND_ALPHA = 0.6f

    fun enter(motion: KeelMotion): EnterTransition = when {
        !motion.animates -> EnterTransition.None
        !motion.moves -> fadeIn(motion.tween(MotionDurations.SHORT))
        else -> slideInHorizontally(motion.tween(MotionDurations.NAV, MotionEasing.Standard)) { it }
    }

    fun exit(motion: KeelMotion): ExitTransition = when {
        !motion.animates -> ExitTransition.None
        !motion.moves -> fadeOut(motion.tween(MotionDurations.SHORT))
        else -> slideOutHorizontally(motion.tween(MotionDurations.NAV, MotionEasing.Standard)) { -it / BEHIND_SHIFT } +
            fadeOut(motion.tween(MotionDurations.NAV, MotionEasing.Standard), targetAlpha = BEHIND_ALPHA)
    }

    fun popEnter(motion: KeelMotion): EnterTransition = when {
        !motion.animates -> EnterTransition.None
        !motion.moves -> fadeIn(motion.tween(MotionDurations.SHORT))
        else -> slideInHorizontally(motion.tween(MotionDurations.NAV, LinearEasing)) { -it / BEHIND_SHIFT } +
            fadeIn(motion.tween(MotionDurations.NAV, LinearEasing), initialAlpha = BEHIND_ALPHA)
    }

    fun popExit(motion: KeelMotion): ExitTransition = when {
        !motion.animates -> ExitTransition.None
        !motion.moves -> fadeOut(motion.tween(MotionDurations.SHORT))
        // With the gesture, going back follows the finger's pace: linear, so it neither runs ahead nor lags behind.
        else -> slideOutHorizontally(motion.tween(MotionDurations.NAV, LinearEasing)) { it }
    }

    /**
     * Opening something that grows from a card (`keelSharedBounds`): the card does all the movement. The new one does not come in
     * from the side (it appears with the growing card) and the one behind stays in place and dims; on going back, the reverse.
     * Reduced and off: as [enter] and [exit] (the card does not grow with reduced motion).
     */
    fun growEnter(motion: KeelMotion): EnterTransition =
        if (motion.moves) fadeIn(motion.tween(MotionDurations.SHORT)) else enter(motion)

    fun growExit(motion: KeelMotion): ExitTransition =
        if (motion.moves) fadeOut(motion.tween(MotionDurations.LONG, MotionEasing.Standard), targetAlpha = BEHIND_ALPHA) else exit(motion)

    fun growPopEnter(motion: KeelMotion): EnterTransition =
        if (motion.moves) fadeIn(motion.tween(MotionDurations.LONG, MotionEasing.Standard), initialAlpha = BEHIND_ALPHA) else popEnter(motion)

    fun growPopExit(motion: KeelMotion): ExitTransition =
        if (motion.moves) fadeOut(motion.tween(MotionDurations.LONG, LinearEasing)) else popExit(motion)


    /**
     * Changing the hub segment: [forward] if the destination is to the right of the current one (Home → the second segment). Like a
     * carousel: both move together, whole and at the same pace (the new one pushes the previous), with no fades, so
     * there is never a gap between them.
     */
    fun segmentEnter(motion: KeelMotion, forward: Boolean): EnterTransition = when {
        !motion.animates -> EnterTransition.None
        !motion.moves -> fadeIn(motion.tween(MotionDurations.SHORT))
        else -> slideInHorizontally(motion.tween(MotionDurations.NAV, MotionEasing.Standard)) { if (forward) it else -it }
    }

    fun segmentExit(motion: KeelMotion, forward: Boolean): ExitTransition = when {
        !motion.animates -> ExitTransition.None
        !motion.moves -> fadeOut(motion.tween(MotionDurations.SHORT))
        else -> slideOutHorizontally(motion.tween(MotionDurations.NAV, MotionEasing.Standard)) { if (forward) -it else it }
    }
}

/**
 * How many times you went back to a hub segment from another (`AppShell` counts it). Home is not recreated when
 * returning to it (it stays underneath): when this number changes, it rebuilds its content so it comes in as a cascade like the
 * others; on going back from something you opened from it, it does not change.
 */
val LocalSegmentArrivals = androidx.compose.runtime.compositionLocalOf { 0 }
