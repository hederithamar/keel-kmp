package dev.keel.foundation.designsystem.motion

import androidx.compose.animation.core.snap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlinx.coroutines.delay

/*
 * The app's motion pieces. Screens use these, not `animate*` directly: that way they all respect the level
 * (`KeelTheme.motion`), only move opacity and transforms (`graphicsLayer`, without re-measuring) and look the same
 * everywhere.
 */

/**
 * Enters once: it fades in and rises a little, staggered by [index] (the first [MotionDurations.MAX_STAGGERED]). It is
 * remembered (also in lists and when returning to the screen): it does not repeat on scroll or on return. If the screen
 * showed its skeleton while loading, it does not enter: it takes the skeleton's place as is ([SkeletonShown]).
 *
 * It stays with `composed` on purpose: it remembers that it already entered with `rememberSaveable` (that is why it does not repeat on return or
 * when scrolling a list) and that only exists in the composition; a `Modifier.Node` has nowhere to store it.
 */
@Suppress("ModifierComposed")
fun Modifier.appearIn(index: Int = 0): Modifier = composed {
    val motion = KeelTheme.motion
    // If its screen showed its skeleton, the content takes its place without entering (there is no blank instant).
    val afterSkeleton = skeletonWasShown()
    var shown by rememberSaveable { mutableStateOf(!motion.animates || afterSkeleton) }
    val progress = remember { Animatable(if (shown) 1f else 0f) }
    val settled = rememberNavSettled()
    LaunchedEffect(Unit) {
        if (shown) return@LaunchedEffect
        motion.waitToEnter(index, settled())
        progress.animateTo(1f, motion.tween(motion.entranceMillis, MotionEasing.Enter))
        shown = true
    }
    val rise = if (motion.moves) 12.dp else 0.dp
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * rise.toPx()
    }
}

/**
 * What an entrance waits for before starting: if the screen is arriving, part of its transition (if it runs at the
 * same time as the slide it is not even noticeable, and if it waits for it to finish, the screen arrives empty), and then its turn by [index].
 */
private suspend fun KeelMotion.waitToEnter(index: Int, settled: Boolean) {
    if (!settled) delay(entranceWaitMillis.toLong())
    delay((index.coerceIn(0, MotionDurations.MAX_STAGGERED) * staggerMillis).toLong())
}

/**
 * A number that counts: the first time from 0 to [target]; afterwards, from its previous value to the new one. Without
 * animations, [target] directly.
 */
@Composable
fun rememberCountUp(target: Int, from: Int = 0): Int {
    val motion = KeelTheme.motion
    var started by rememberSaveable { mutableStateOf(false) }
    val value = remember { Animatable(if (started || !motion.animates) target.toFloat() else from.toFloat()) }
    LaunchedEffect(target) {
        value.animateTo(target.toFloat(), motion.tween(MotionDurations.LONG, MotionEasing.Standard))
        started = true
    }
    return value.value.toInt()
}

/**
 * A bar that fills: the first time from [from] (0, or what it had the last time it was seen, so that the
 * progress is noticeable); afterwards it follows [target]. Between 0 and 1.
 */
@Composable
fun rememberFill(target: Float, from: Float = 0f): Float {
    val motion = KeelTheme.motion
    var started by rememberSaveable { mutableStateOf(false) }
    val value = remember { Animatable(if (started || !motion.animates) target else from.coerceIn(0f, 1f)) }
    LaunchedEffect(target) {
        value.animateTo(target.coerceIn(0f, 1f), motion.tween(MotionDurations.LONG, MotionEasing.Standard))
        started = true
    }
    return value.value
}

/** Shrinks a little while pressed: the touch is felt. It needs the same [interactionSource] as the `clickable`. */
fun Modifier.pressScale(interactionSource: InteractionSource): Modifier = this then PressScaleElement(interactionSource)

/**
 * Appears with a short bounce (a check, "Done!", the small cards on a cover), staggered by
 * [index] (if the screen is arriving, from the middle of its transition). Reduced: only a fade. Like
 * [appearIn], it is remembered: it does not repeat when returning to the screen (that is why it stays with `composed`, like [appearIn]).
 */
@Suppress("ModifierComposed")
fun Modifier.popIn(index: Int = 0): Modifier = composed {
    val motion = KeelTheme.motion
    var shown by rememberSaveable { mutableStateOf(!motion.animates) }
    val progress = remember { Animatable(if (shown) 1f else 0f) }
    val settled = rememberNavSettled()
    LaunchedEffect(Unit) {
        if (shown) return@LaunchedEffect
        motion.waitToEnter(index, settled())
        progress.animateTo(1f, motion.energetic())
        shown = true
    }
    graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        val scale = if (motion.moves) 0.6f + 0.4f * progress.value else 1f
        scaleX = scale
        scaleY = scale
    }
}

/**
 * A short bounce when [trigger] changes (not on appearing): "it was saved". Reduced: nothing (the change is already visible).
 * Only with full motion.
 */
fun Modifier.bounceOn(trigger: Any?): Modifier = this then BounceElement(trigger)

/**
 * A number that changes smoothly (the font size with A−/A+) instead of jumping. Without animations, instantly.
 */
@Composable
fun rememberSmooth(target: Float): Float {
    val motion = KeelTheme.motion
    val value by animateFloatAsState(target, if (motion.animates) motion.tween(MotionDurations.MEDIUM, MotionEasing.Standard) else snap())
    return value
}

/**
 * A position that slides to [target] (the indicator of [dev.keel.foundation.designsystem.component.KeelSegmented]).
 * Only with full motion: reduced or off, it jumps instantly (nothing slides).
 */
@Composable
fun rememberGlide(target: Float): Float {
    val motion = KeelTheme.motion
    val value by animateFloatAsState(target, if (motion.moves) motion.tween(MotionDurations.MEDIUM, MotionEasing.Standard) else snap())
    return value
}

/** A short side-to-side shake when [trigger] changes (and is not null): "that was not it". Only with full motion. */
fun Modifier.shakeOn(trigger: Any?): Modifier = this then ShakeElement(trigger)

/**
 * Switches from one step to another: the new one enters from the side you are moving toward (forward from the right, back from the
 * left) with a fade. Reduced: only the fade; off: it switches instantly.
 */
@Composable
fun <S : Comparable<S>> KeelStepTransition(
    targetState: S,
    modifier: Modifier = Modifier,
    content: @Composable (S) -> Unit,
) = KeelStepTransition(targetState, isForward = { from, to -> to > from }, modifier = modifier, content = content)

/**
 * The same, for a state that does not order itself: [isForward] says which way you are moving and [contentKey] when it is "another
 * step" (as long as the key does not change, the content updates in place, without a transition).
 */
@Composable
fun <S> KeelStepTransition(
    targetState: S,
    isForward: (from: S, to: S) -> Boolean,
    modifier: Modifier = Modifier,
    contentKey: (S) -> Any? = { it },
    content: @Composable (S) -> Unit,
) {
    val motion = KeelTheme.motion
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        contentAlignment = Alignment.TopCenter,
        transitionSpec = { stepTransform(motion, isForward(initialState, targetState)) },
        contentKey = contentKey,
        label = "paso", // fixed-text: animation name for tooling, never shown
    ) { content(it) }
}

private fun <S> AnimatedContentTransitionScope<S>.stepTransform(motion: KeelMotion, forward: Boolean): ContentTransform {
    if (!motion.animates) return EnterTransition.None togetherWith ExitTransition.None
    val fadeIn = fadeIn(motion.tween(MotionDurations.MEDIUM, MotionEasing.Enter))
    val fadeOut = fadeOut(motion.tween(MotionDurations.SHORT, MotionEasing.Exit))
    if (!motion.moves) return fadeIn togetherWith fadeOut
    val enter = fadeIn + slideInHorizontally(motion.tween(MotionDurations.MEDIUM, MotionEasing.Enter)) { w -> (if (forward) w else -w) / 8 }
    val exit = fadeOut + slideOutHorizontally(motion.tween(MotionDurations.SHORT, MotionEasing.Exit)) { w -> (if (forward) -w else w) / 8 }
    return enter togetherWith exit
}

/**
 * Swap one thing for another in the same place with a short fade (without moving or animating size): another
 * design, another view of the same card. With [MotionLevel.Off] it switches instantly. For steps with a direction, use
 * [KeelStepTransition].
 */
@Composable
fun <S> KeelCrossfade(
    targetState: S,
    modifier: Modifier = Modifier,
    contentKey: (S) -> Any? = { it },
    content: @Composable (S) -> Unit,
) {
    val motion = KeelTheme.motion
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        contentAlignment = Alignment.TopCenter,
        transitionSpec = {
            if (!motion.animates) {
                (EnterTransition.None togetherWith ExitTransition.None).using(null)
            } else {
                (fadeIn(motion.tween(MotionDurations.MEDIUM, MotionEasing.Enter)) togetherWith
                    fadeOut(motion.tween(MotionDurations.SHORT, MotionEasing.Exit))).using(null)
            }
        },
        contentKey = contentKey,
        label = "fundido", // fixed-text: animation name for tooling, never shown
    ) { content(it) }
}

/** Short vibrations for what gets resolved: success and error. They do not depend on animations. */
class KeelHaptics internal constructor(private val perform: (HapticFeedbackType) -> Unit) {
    fun success() = perform(HapticFeedbackType.Confirm)
    fun error() = perform(HapticFeedbackType.Reject)
}

@Composable
fun rememberKeelHaptics(): KeelHaptics {
    val haptics = LocalHapticFeedback.current
    return remember(haptics) { KeelHaptics { haptics.performHapticFeedback(it) } }
}

/**
 * Spins like a coin once (a newly earned badge) and reports when done ([onDone]) so it is not repeated. Reduced:
 * a soft blink; off: nothing (but it still reports).
 */
fun Modifier.coinFlip(play: Boolean, onDone: () -> Unit = {}): Modifier = this then CoinFlipElement(play, onDone)

/**
 * A shine that sweeps across once, diagonally (over something already clipped to its shape: apply it after `clip`). Only with
 * full motion.
 */
fun Modifier.shineOnce(play: Boolean): Modifier = this then ShineElement(play)

/**
 * Lighting up (the streak flame): from 0 to 1 with a bounce; whoever uses it translates it into color and size. [strong] bounces
 * a little more (it lit up because today counted). If it should not light up ([play] false) or there are no animations, 1 at once.
 */
@Composable
fun rememberIgnition(play: Boolean, strong: Boolean = false): Float {
    val motion = KeelTheme.motion
    val value = remember { Animatable(if (play && motion.animates) 0f else 1f) }
    LaunchedEffect(play) {
        if (!play || !motion.animates) return@LaunchedEffect
        value.snapTo(0f)
        delay(MotionDurations.MEDIUM.toLong())
        val spec = if (motion.moves) {
            spring<Float>(dampingRatio = if (strong) 0.35f else 0.5f, stiffness = Spring.StiffnessLow)
        } else {
            motion.tween(MotionDurations.SHORT)
        }
        value.animateTo(1f, spec)
    }
    return value.value
}

/**
 * Painting itself (the completed-streak screen): from 0 to 1 when [lit] becomes true. If it was already lit when appearing,
 * 1 at once: it is only painted when it happens. Full: slow and smooth (whoever uses it turns it into a growing circle);
 * reduced: a short fade; off: direct.
 */
@Composable
fun rememberReveal(lit: Boolean): Float {
    val motion = KeelTheme.motion
    val value = remember { Animatable(if (lit) 1f else 0f) }
    LaunchedEffect(lit) {
        when {
            !lit -> value.snapTo(0f)
            value.value >= 1f -> Unit
            !motion.animates -> value.snapTo(1f)
            !motion.moves -> value.animateTo(1f, motion.tween(MotionDurations.SHORT))
            else -> value.animateTo(1f, tween(MotionDurations.REVEAL, easing = MotionEasing.Standard))
        }
    }
    return value.value
}

/** A checkmark drawn in one stroke (when finishing something). Without animations, complete. */
@Composable
fun KeelAnimatedCheck(color: Color, modifier: Modifier = Modifier, strokeWidth: Dp = 2.5.dp) {
    val motion = KeelTheme.motion
    var drawn by rememberSaveable { mutableStateOf(!motion.animates) }
    val progress = remember { Animatable(if (drawn) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (drawn) return@LaunchedEffect
        progress.animateTo(1f, motion.tween(MotionDurations.LONG, MotionEasing.Enter, delayMillis = MotionDurations.SHORT))
        drawn = true
    }
    Canvas(modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.2f, size.height * 0.52f)
            lineTo(size.width * 0.42f, size.height * 0.72f)
            lineTo(size.width * 0.8f, size.height * 0.3f)
        }
        val measure = PathMeasure().apply { setPath(path, false) }
        val partial = Path()
        measure.getSegment(0f, measure.length * progress.value, partial, true)
        drawPath(partial, color, style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/**
 * A flash that signals "this is new": it is 1 for a moment and fades to 0 (e.g. the gold border of the destination that
 * just entered the navigation). Only if [active] the first time it is composed; it is remembered (it does not repeat on
 * return). With "Off", 0 from the start: no flash.
 */
@Composable
fun rememberFlash(active: Boolean): Float {
    val motion = KeelTheme.motion
    var done by rememberSaveable { mutableStateOf(!active || !motion.animates) }
    val value = remember { Animatable(if (done) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (done) return@LaunchedEffect
        delay(FLASH_HOLD_MS)
        value.animateTo(0f, tween(FLASH_FADE_MS, easing = MotionEasing.Standard))
        done = true
    }
    return value.value
}

private const val FLASH_HOLD_MS = 900L
private const val FLASH_FADE_MS = 600

/**
 * An entrance that plays once on appearing: from 0 to 1 in [durationMs], after [delayMs] (e.g. the background that comes out
 * behind the arches on the access screen). It is remembered. If the motion is not full, 1 from the start (whoever uses it
 * decides what to do with the fade). [easing]: linear when whoever draws it builds its own timings (e.g. a drawing
 * that goes through several stages and needs each one to last as long as it says).
 */
@Composable
fun rememberEntrance(delayMs: Long = 0, durationMs: Int = MotionDurations.LONG, easing: Easing = MotionEasing.Enter): Float {
    val motion = KeelTheme.motion
    var done by rememberSaveable { mutableStateOf(!motion.moves) }
    val value = remember { Animatable(if (done) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (done) return@LaunchedEffect
        delay(delayMs)
        value.animateTo(1f, tween(durationMs, easing = easing))
        done = true
    }
    return value.value
}
