package dev.keel.foundation.designsystem.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import dev.keel.foundation.common.MotionPreference

/**
 * How much the app moves. [resolveMotionLevel] decides it from what the person chose, what the system asks for and the
 * device; the `motion/` pieces respect it on their own, so no screen has to ask for it.
 */
enum class MotionLevel {
    /** Everything: entrances, scrolling, springs. */
    Full,

    /** Only short fades: nothing slides or bounces. */
    Reduced,

    /** Nothing is animated: everything appears instantly. */
    Off,
}

/** What the system says: animations off, "reduce motion" (accessibility) or a limited device. */
data class SystemMotion(val off: Boolean = false, val reduce: Boolean = false, val constrained: Boolean = false)

/**
 * The person's choice rules if it asks for less; on automatic, the system: off → [MotionLevel.Off]; reduce
 * motion, battery saver or low memory → [MotionLevel.Reduced]. Asking for "automatic" never turns on what the
 * system turned off.
 */
fun resolveMotionLevel(preference: MotionPreference, system: SystemMotion): MotionLevel {
    val fromSystem = when {
        system.off -> MotionLevel.Off
        system.reduce || system.constrained -> MotionLevel.Reduced
        else -> MotionLevel.Full
    }
    val chosen = when (preference) {
        MotionPreference.Auto -> MotionLevel.Full
        MotionPreference.Reduced -> MotionLevel.Reduced
        MotionPreference.Off -> MotionLevel.Off
    }
    return maxOf(fromSystem, chosen)
}

/** The app's durations (ms). Nothing goes past [LONG] (except [CELEBRATE]): more than that already feels slow. */
object MotionDurations {
    /** Response to a touch, a check. */
    const val SHORT = 150

    /** Entering or changing something on screen. */
    const val MEDIUM = 250

    /** Filling a bar, counting a number. */
    const val LONG = 400

    /** Changing screens: the new one crosses the full width (`KeelNavTransitions`). */
    const val NAV = 340

    /** A celebration (a badge's coin, the streak's fire): together with [REVEAL], the only ones that go past [LONG]. */
    const val CELEBRATE = 700

    /** The screen that is painted in the streak theme on meeting it: slow on purpose, you can see it spread out from the flame. */
    const val REVEAL = 900

    /**
     * A cover's motif (the sprout, the sun, the pieces) drawing itself on arrival: slow
     * on purpose, so you can see it grow (at 600 ms it went by unnoticed). Only those three.
     */
    const val HERO_MOTIF = 1_600

    /** A section's arrival (`rememberArrival`): from the first piece to the last, the whole gesture. */
    const val ARRIVAL = 600

    /** Between one element and the next in a staggered entrance. */
    const val STAGGER = 45

    /** Only the first ones are staggered; the rest come in together. */
    const val MAX_STAGGERED = 6
}

/** Curves: what enters brakes on arrival; what leaves accelerates on going. */
object MotionEasing {
    val Standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val Enter: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val Exit: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
}

/**
 * The motion tokens with the level already applied: `KeelTheme.motion`. In [MotionLevel.Reduced] everything is a short
 * fade and in [MotionLevel.Off], instant.
 */
@Immutable
data class KeelMotion(val level: MotionLevel = MotionLevel.Full, val brisk: Boolean = false) {
    /** Something is animated (even if just a fade). */
    val animates: Boolean get() = level != MotionLevel.Off

    /** Sliding, scaling or bouncing is allowed. */
    val moves: Boolean get() = level == MotionLevel.Full

    /** How much of the arrival transition an entrance waits for ([appearIn], [popIn]): half, or a quarter if [brisk]. */
    internal val entranceWaitMillis: Int get() = if (brisk) MotionDurations.NAV / 4 else MotionDurations.NAV / 2

    /** The step between one entrance and the next. */
    internal val staggerMillis: Int get() = if (brisk) MotionDurations.STAGGER * 2 / 3 else MotionDurations.STAGGER

    /** How long a section's arrival ([rememberArrival]) lasts with full motion. */
    internal val arrivalMillis: Int get() = if (brisk) MotionDurations.ARRIVAL * 3 / 5 else MotionDurations.ARRIVAL

    /** How long an [appearIn] entrance lasts. */
    internal val entranceMillis: Int get() = if (brisk) MotionDurations.MEDIUM * 4 / 5 else MotionDurations.MEDIUM

    /** A transition with [durationMillis] and [easing]; reduced, it lasts at most [MotionDurations.SHORT]. */
    fun <T> tween(durationMillis: Int = MotionDurations.MEDIUM, easing: Easing = MotionEasing.Standard, delayMillis: Int = 0): FiniteAnimationSpec<T> =
        when (level) {
            MotionLevel.Full -> tween(durationMillis, delayMillis, easing)
            MotionLevel.Reduced -> tween(minOf(durationMillis, MotionDurations.SHORT), 0, MotionEasing.Standard)
            MotionLevel.Off -> snap()
        }

    /** For reading and concentrating: arrives without a bounce. */
    fun <T> gentle(): FiniteAnimationSpec<T> = when (level) {
        MotionLevel.Full -> spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
        else -> tween()
    }

    /** For what celebrates: a short bounce. */
    fun <T> energetic(): FiniteAnimationSpec<T> = when (level) {
        MotionLevel.Full -> spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)
        else -> tween()
    }
}

internal val LocalKeelMotion = staticCompositionLocalOf { KeelMotion() }

/** Publishes the motion level (`KeelTheme` calls it). */
@Composable
internal fun ProvideMotion(preference: MotionPreference, content: @Composable () -> Unit) {
    val system = rememberSystemMotion()
    val motion = remember(preference, system) { KeelMotion(resolveMotionLevel(preference, system)) }
    CompositionLocalProvider(LocalKeelMotion provides motion, content = content)
}

/**
 * The entrances inside [content] are snappier (they wait less, stagger closer together and last a bit less; a section's
 * arrival, [rememberArrival], does not wait for the full transition): for a
 * cover that is seen again often, like Home, where the full cascade feels slow. It does not change the level.
 */
@Composable
fun KeelBriskEntrances(content: @Composable () -> Unit) {
    val motion = LocalKeelMotion.current
    val brisk = remember(motion) { motion.copy(brisk = true) }
    CompositionLocalProvider(LocalKeelMotion provides brisk, content = content)
}

/** What the system asks for on this platform. */
@Composable
internal expect fun rememberSystemMotion(): SystemMotion
