package dev.keel.foundation.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.motion.MotionLevel
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlin.math.ceil
import kotlin.math.roundToInt

/** The `testTag` of the loading indicator, for tests. */
const val SPINNER_TAG = "spinner"

private const val TURN = 360f
private const val TURN_MILLIS = 900
private const val ARC = 270f

/** Less than this is not enough to decelerate: one more turn is made. */
private const val SHORT_STOP = 90f

/**
 * Where the spin ends when the load finishes: when closing the current turn, or one more if that one is less than a quarter
 * short (braking in so little would look like a cut).
 */
internal fun settleAngle(angle: Float): Float {
    val next = ceil(angle / TURN) * TURN
    return if (next - angle < SHORT_STOP) next + TURN else next
}

/** How long it takes to get there: slower than the spin, because it is braking. */
internal fun settleMillis(angle: Float): Int = ((settleAngle(angle) - angle) / TURN * TURN_MILLIS * 1.5f).roundToInt()

/**
 * A [KeelSpinner]'s spin. [visible] stays `true` for a moment after the load ends: however long it takes to
 * close its turn. Whoever swaps the indicator for something else (a button's text) decides with [visible], not with the load.
 */
@Stable
class SpinnerState internal constructor(visible: Boolean) {
    internal val angle = Animatable(0f)

    var visible: Boolean by mutableStateOf(visible)
        internal set
}

/**
 * Spins while [loading] is `true` and, when it ends, **closes its turn while braking** instead of stopping dead. With
 * reduced motion it spins but goes away instantly; with no motion, it does not spin.
 */
@Composable
fun rememberSpinner(loading: Boolean): SpinnerState {
    val state = remember { SpinnerState(visible = loading) }
    val level = KeelTheme.motion.level
    LaunchedEffect(loading, level) {
        if (loading) {
            state.visible = true
            if (level == MotionLevel.Off) return@LaunchedEffect
            while (true) {
                state.angle.animateTo(state.angle.value + TURN, tween(TURN_MILLIS, easing = LinearEasing))
                state.angle.snapTo(state.angle.value % TURN)
            }
        } else if (state.visible) {
            if (level == MotionLevel.Full) {
                val from = state.angle.value
                state.angle.animateTo(settleAngle(from), tween(settleMillis(from), easing = LinearOutSlowInEasing))
            }
            state.angle.snapTo(0f)
            state.visible = false
        }
    }
    return state
}

/**
 * The app's loading indicator: an arc that spins. It does not remove itself: it is shown while [SpinnerState.visible].
 *
 * ```
 * val spinner = rememberSpinner(loading)
 * if (spinner.visible) KeelSpinner(spinner) else Text("Save")
 * ```
 */
@Composable
fun KeelSpinner(
    state: SpinnerState,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 20.dp,
    strokeWidth: Dp = 2.dp,
) {
    Canvas(modifier.size(size).testTag(SPINNER_TAG)) {
        val stroke = strokeWidth.toPx()
        drawArc(
            color = color,
            startAngle = state.angle.value - 90f,
            sweepAngle = ARC,
            useCenter = false,
            topLeft = Offset(stroke / 2, stroke / 2),
            size = Size(this.size.width - stroke, this.size.height - stroke),
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
    }
}

/** The single-line one, for where nothing takes over: `KeelSpinner(loading = true)`. */
@Composable
fun KeelSpinner(loading: Boolean, modifier: Modifier = Modifier, color: Color = LocalContentColor.current, size: Dp = 20.dp, strokeWidth: Dp = 2.dp) {
    val state = rememberSpinner(loading)
    if (state.visible) KeelSpinner(state, modifier, color, size, strokeWidth)
}
