package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.motion.pressScale
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color

/**
 * A date as a block: on top the day of the week ([weekday], "SAT") and below the number or the time ([day], "28" or
 * "11:00"). In the brand blue; with [onBrand] (over the blue card), in the gold accent so it stands out.
 */
@Composable
fun KeelDateBlock(weekday: String, day: String, modifier: Modifier = Modifier, onBrand: Boolean = false) {
    val colors = KeelTheme.colors
    val background = if (onBrand) colors.brandAccent.color else colors.brand.color
    val content = if (onBrand) colors.onBrandAccent.color else colors.onBrand.color
    Column(
        modifier
            .semantics(mergeDescendants = true) {}
            .clip(RoundedCornerShape(KeelTheme.shapes.medium.dp))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(weekday, style = KeelTheme.typography.labelSmall, color = content, maxLines = 1)
        Text(day, style = KeelTheme.typography.titleLarge, color = content, maxLines = 1)
    }
}

/**
 * A day to pick in a row of dates (56 wide): the day of the week, the number and, if [marked] (it already has
 * something, e.g. a program), an accent dot below. The chosen one ([selected]) is filled in `actionPrimary`. It
 * shrinks a little when tapped.
 */
@Composable
fun KeelDayCell(
    weekday: String,
    day: String,
    selected: Boolean,
    marked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = KeelTheme.colors
    val shape = RoundedCornerShape(KeelTheme.shapes.medium.dp)
    val press = remember { MutableInteractionSource() }
    Column(
        modifier
            .width(56.dp)
            .pressScale(press)
            .clip(shape)
            .background(if (selected) colors.actionPrimary.color else colors.surface.color)
            .then(if (selected) Modifier else Modifier.border(1.dp, colors.border.color, shape))
            .semantics(mergeDescendants = true) { this.selected = selected }
            .clickable(interactionSource = press, indication = LocalIndication.current, role = Role.Tab, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            weekday,
            style = KeelTheme.typography.labelSmall,
            color = if (selected) colors.onActionPrimary.color else colors.textSecondary.color,
            maxLines = 1,
        )
        Text(
            day,
            style = KeelTheme.typography.titleMedium,
            color = if (selected) colors.onActionPrimary.color else colors.textPrimary.color,
            maxLines = 1,
        )
        Spacer(Modifier.height(4.dp))
        Box(Modifier.size(6.dp).clip(CircleShape).background(if (marked) colors.accent.color else Color.Transparent))
    }
}

/**
 * A row of a timeline (an event's order): on the left the rail with the line and a dot with a border in
 * [dotColor] (`textSecondary` if null), centered with the content; on the right, [content]. Without the segment above
 * on the first ([isFirst]) or the one below on the last ([isLast]), so the line starts and ends at a dot. The
 * line is as tall as the content.
 */
@Composable
fun KeelTimelineRow(
    dotColor: Color?,
    isFirst: Boolean,
    isLast: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = KeelTheme.colors
    val line = colors.border.color
    val fill = colors.surface.color
    val ring = dotColor ?: colors.textSecondary.color
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .width(RailWidth)
                .fillMaxHeight()
                .drawBehind {
                    val center = Offset(size.width / 2, size.height / 2)
                    val top = if (isFirst) center.y else 0f
                    val bottom = if (isLast) center.y else size.height
                    if (bottom > top) {
                        drawLine(line, Offset(center.x, top), Offset(center.x, bottom), strokeWidth = 2.dp.toPx())
                    }
                    val stroke = 2.dp.toPx()
                    val radius = DotSize.toPx() / 2
                    drawCircle(fill, radius, center)
                    drawCircle(ring, radius - stroke / 2, center, style = Stroke(stroke))
                },
        )
        Box(Modifier.weight(1f).padding(start = 10.dp)) { content() }
    }
}

private val RailWidth = 16.dp
private val DotSize = 12.dp
