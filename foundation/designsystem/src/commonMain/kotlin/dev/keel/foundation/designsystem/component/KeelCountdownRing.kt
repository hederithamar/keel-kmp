package dev.keel.foundation.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color
import kotlin.math.ceil
import kotlinx.coroutines.delay

/**
 * A countdown of [seconds] seconds: a ring that empties backwards (counterclockwise, from the top) with the
 * remaining second in the center. While [running], it counts; on reaching zero it calls [onDone]. If it stops
 * running, it pauses. With motion off, the ring drops second by second instead of sliding.
 */
@Composable
fun KeelCountdownRing(
    seconds: Int,
    running: Boolean,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
) {
    val colors = KeelTheme.colors
    val motion = KeelTheme.motion
    val done by rememberUpdatedState(onDone)
    val left = remember { Animatable(1f) }
    if (running) {
        LaunchedEffect(seconds) {
            left.snapTo(1f)
            if (motion.animates) {
                left.animateTo(0f, tween(durationMillis = seconds * 1_000, easing = LinearEasing))
            } else {
                for (s in seconds - 1 downTo 0) {
                    delay(1_000)
                    left.snapTo(s / seconds.toFloat())
                }
            }
            done()
        }
    }
    val number = ceil(left.value * seconds).toInt().coerceAtLeast(0)
    val track = colors.border.color
    val ring = colors.textAccent.color
    Box(modifier.size(size).semantics { contentDescription = Texts.Design.seconds(number) }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - stroke.width, this.size.height - stroke.width)
            val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(track, startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
            // From the top and counterclockwise: what is left is gathered backwards.
            drawArc(ring, startAngle = -90f, sweepAngle = -360f * left.value, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        }
        Text(number.toString(), style = KeelTheme.typography.titleMedium, color = colors.textPrimary.color)
    }
}
