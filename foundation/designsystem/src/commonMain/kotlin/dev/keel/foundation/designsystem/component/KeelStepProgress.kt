package dev.keel.foundation.designsystem.component

import androidx.compose.ui.platform.testTag
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.drawBehind
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.motion.MotionEasing
import androidx.compose.animation.animateColorAsState
import dev.keel.foundation.designsystem.motion.MotionDurations
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import dev.keel.foundation.designsystem.motion.rememberFill
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color

/** How a [KeelStepProgress] is drawn. */
enum class StepProgressStyle {
    /** One dot per step; the current one stretches (22×6) and the done ones go in `success`. For steps walked one by one. */
    Dots,

    /** 4-high segments that share the width; the done ones go in `actionPrimary`. For a journey. */
    Bar,
}

/**
 * Progress by steps. [current] is the index of the current step (0 = first). With [StepProgressStyle.Bar] the segments
 * fill up to and including [current]; with [StepProgressStyle.Dots], the previous ones go as done.
 * The bar takes whatever width it is given; the dots, only their own. With [onBrand] (over the brand blue, like the
 * welcome screen), the dots are white and the current one gold.
 */
@Composable
fun KeelStepProgress(
    total: Int,
    current: Int,
    modifier: Modifier = Modifier,
    style: StepProgressStyle = StepProgressStyle.Dots,
    onBrand: Boolean = false,
    /** In the bar: tapping a segment goes to that step, if [canSelect] allows it (the ones already seen). Without it, it is not tappable. */
    onSelect: ((index: Int) -> Unit)? = null,
    canSelect: (index: Int) -> Boolean = { true },
    /** In the bar: the color of what has advanced (its color family's); without it, the primary action's. */
    barColor: Color? = null,
) {
    val colors = KeelTheme.colors
    val motion = KeelTheme.motion
    // When advancing, the color arrives in an instant: the step is noticed without it jumping.
    @Composable
    fun animated(target: Color) = animateColorAsState(target, motion.tween(MotionDurations.MEDIUM)).value
    when (style) {
        StepProgressStyle.Dots -> Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            repeat(total) { i ->
                Box(
                    Modifier
                        .padding(horizontal = 3.dp)
                        .size(width = if (i == current) 22.dp else 6.dp, height = 6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            animated(
                                when {
                                    onBrand && i == current -> colors.brandAccent.color
                                    onBrand -> colors.onBrand.color.copy(alpha = if (i < current) 0.7f else 0.35f)
                                    i < current -> colors.success.color
                                    i == current -> colors.actionPrimary.color
                                    else -> colors.border.color
                                },
                            ),
                        ),
                )
            }
        }

        StepProgressStyle.Bar -> Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(total) { i ->
                // Each segment fills from left to right on reaching its step (it is drawn, not re-measured).
                val fill by animateFloatAsState(if (i <= current) 1f else 0f, motion.tween(MotionDurations.LONG, MotionEasing.Standard))
                val bar = barColor ?: colors.actionPrimary.color
                val tappable = onSelect != null && i != current && canSelect(i)
                // The touch area is taller than the bar (4 dp is hard to hit with a finger).
                Box(
                    Modifier
                        .weight(1f)
                        // For tests (`id: "step.bar.0"`).
                        .testTag("step.bar.$i")
                        .then(if (tappable) Modifier.clickable(onClickLabel = Texts.Design.Steps.goToStep(i + 1)) { onSelect?.invoke(i) } else Modifier)
                        .padding(vertical = 10.dp),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(colors.border.color)
                            .drawBehind { drawRect(bar, size = size.copy(width = size.width * fill)) },
                    )
                }
            }
        }
    }
}

/** State of a [KeelStepDot]. */
enum class StepState { Done, Current, Pending }

/** 28 circle with a step's number: done (check mark on `success`), the current one (12 % disc) or pending. */
@Composable
fun KeelStepDot(number: Int, state: StepState, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val (bg, fg) = when (state) {
        StepState.Done -> colors.success.color to Color.White
        StepState.Current -> colors.actionPrimary.color.copy(alpha = 0.12f) to colors.actionPrimary.color
        StepState.Pending -> colors.surfaceSecondary.color to colors.textSecondary.color
    }
    Box(modifier.size(28.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        if (state == StepState.Done) {
            Icon(CheckGlyph, contentDescription = Texts.Design.Steps.finished, tint = fg, modifier = Modifier.size(16.dp))
        } else {
            Text("$number", style = KeelTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = fg)
        }
    }
}

private val CheckGlyph: ImageVector by lazy {
    ImageVector.Builder(name = "check", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .apply {
            addPath(
                pathData = PathParser().parsePathString("M5 12l5 5 9-10").toNodes(),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        .build()
}

/**
 * The head of a journey through named steps (building an order: "Day", "Products", "Delivery"…): the segment
 * bar (the done ones and the current one in `actionPrimary`, they fill on arrival) and below the name of each step, the
 * current one highlighted and the done ones with "✓". The steps for which [canGoTo] says yes (by default, the previous ones)
 * can be tapped and call [onStep] with their index.
 */
@Composable
fun KeelStepHeader(
    steps: List<String>,
    current: Int,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
    canGoTo: (Int) -> Boolean = { it < current },
) {
    val colors = KeelTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            steps.indices.forEach { i ->
                // Each segment fills from left to right on reaching its step (it is drawn, not re-measured).
                val fill = rememberFill(if (i <= current) 1f else 0f)
                val bar = colors.actionPrimary.color
                Box(
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(colors.border.color)
                        .drawBehind { drawRect(bar, size = size.copy(width = size.width * fill)) },
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            steps.forEachIndexed { i, name ->
                val isCurrent = i == current
                val tappable = canGoTo(i)
                val state = when {
                    i < current -> Texts.Design.Steps.stateDone(i + 1, steps.size)
                    isCurrent -> Texts.Design.Steps.stateCurrent(i + 1, steps.size)
                    else -> Texts.Design.Steps.statePending(i + 1, steps.size)
                }
                Text(
                    if (i < current) "$name ✓" else name,
                    style = if (isCurrent) KeelTheme.typography.labelLarge else KeelTheme.typography.labelMedium,
                    color = if (isCurrent) colors.textPrimary.color else colors.textSecondary.color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .then(if (tappable) Modifier.clickable(role = Role.Button, onClickLabel = Texts.Design.Steps.goTo(name)) { onStep(i) } else Modifier)
                        .semantics { stateDescription = state }
                        .padding(vertical = 2.dp),
                )
            }
        }
    }
}
