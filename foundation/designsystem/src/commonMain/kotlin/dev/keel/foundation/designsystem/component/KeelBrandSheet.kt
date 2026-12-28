package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.Color
import kotlin.math.hypot
import dev.keel.foundation.designsystem.motion.appearIn
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.LocalAppBackdrop
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/**
 * The frame of the entry screens (sign-in, welcome and "All set"): at the top, over the background supplied by
 * whoever uses it (the brand blue), the [hero]; below, a white sheet with [sheet]. The sheet takes what its content
 * needs and the hero settles into what is left, with a minimum; if its content does not fit (a long title on a small
 * screen), the hero grows instead of being cut and everything slides with [scroll]. That is why the hero's content uses
 * `heightIn(min = height)` and not `fillMaxSize()`. [spacing] separates what is on the sheet. The hero receives its height, in case something (the sunset) shrinks with it.
 */
@Composable
fun KeelBrandSheet(
    hero: @Composable BoxScope.(height: Dp) -> Unit,
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
    spacing: Dp = Spacing.m,
    sheet: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        var sheetPx by remember { mutableIntStateOf(0) }
        val heroMin = max(maxHeight * 0.3f, 240.dp)
        val heroHeight = max(heroMin, maxHeight - with(density) { sheetPx.toDp() })
        Column(Modifier.fillMaxSize().imePadding().verticalScroll(scroll)) {
            Box(Modifier.fillMaxWidth().heightIn(min = heroHeight)) { hero(heroHeight) }
            Column(
                Modifier.fillMaxWidth().onSizeChanged { sheetPx = it.height }.appearIn(2).clip(SheetShape)
                    .background(KeelTheme.colors.surface.color)
                    .windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = Spacing.l, vertical = Spacing.l),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(Modifier.widthIn(max = 440.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing), content = sheet)
            }
        }
    }
}

/**
 * The background of a [KeelBrandSheet] hero: a grid of dots that starts in the top right corner and fades out toward
 * the text ([progress] from 0 to 1: it keeps spreading; at 1 it is complete). It is neutral on purpose: a project
 * puts its illustration in its `AppLook.backdrop`, and it is drawn here instead of the dots. It shrinks with the hero's height ([heroHeight]); if the hero reaches the top, whoever
 * uses it passes the status bar margin in [modifier].
 */
@Composable
fun BoxScope.KeelBackdrop(progress: Float, heroHeight: Dp, modifier: Modifier = Modifier) {
    LocalAppBackdrop.current?.let { own ->
        with(own) { Draw(progress, heroHeight, modifier) }
        return
    }
    val dots = KeelTheme.colors.brandAccent.color
    Canvas(modifier.align(Alignment.TopEnd).size(width = 260.dp, height = min(190.dp, heroHeight * 0.46f))) {
        drawDotField(dots, reach = size.width * (0.35f + 0.65f * progress))
    }
}

/**
 * The brand's grid of dots: it starts at a right corner ([corner]; without it, the top one) and fades out at [reach]
 * from it. With [upward] it grows upward (for a bottom corner). [strength]: how visible it is next to the corner.
 */
internal fun DrawScope.drawDotField(
    color: Color,
    reach: Float,
    corner: Offset = Offset(size.width, 0f),
    upward: Boolean = false,
    strength: Float = 0.5f,
) {
    if (reach <= 0f) return
    val step = 20.dp.toPx()
    val radius = 1.5.dp.toPx()
    val direction = if (upward) -1f else 1f
    var row = step / 2
    while (row < reach) {
        var column = step / 2
        while (column < reach) {
            // How far it is from the corner, from 0 (in it) to 1 (where it can no longer be seen).
            val away = hypot(column, row) / reach
            if (away < 1f) {
                drawCircle(color.copy(alpha = strength * (1f - away) * (1f - away)), radius, Offset(corner.x - column, corner.y + direction * row))
            }
            column += step
        }
        row += step
    }
}
