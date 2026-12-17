package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.model.IconToken
import dev.keel.foundation.designsystem.motion.pressScale
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/**
 * An invitation to create something that does not exist yet ("Build this Saturday's program"): a circle with "+", the
 * title, the subtitle and the arrow, with a dotted border so it reads as a space to fill. It shrinks a little when
 * tapped.
 */
@Composable
fun KeelActionCard(title: String, subtitle: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val radius = KeelTheme.shapes.large.dp
    val shape = RoundedCornerShape(radius)
    val dash = colors.border.color
    val press = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .pressScale(press)
            .clip(shape)
            .background(colors.surface.color)
            .drawBehind {
                // The dotted border, inside the card (half a stroke inward so the clip does not cut it).
                val stroke = 1.5.dp.toPx()
                drawRoundRect(
                    color = dash,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(radius.toPx() - stroke / 2),
                    style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                )
            }
            .clickable(interactionSource = press, indication = LocalIndication.current, role = Role.Button, onClick = onClick)
            .padding(Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(colors.actionPrimary.color), contentAlignment = Alignment.Center) {
            Icon(KeelIcons.Add, contentDescription = null, tint = colors.onActionPrimary.color, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title, style = KeelTheme.typography.titleSmall, color = colors.textPrimary.color, maxLines = 2, overflow = TextOverflow.Ellipsis)
            subtitle?.let {
                Text(it, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(IconToken.ChevronRight.imageVector, contentDescription = null, tint = colors.textSecondary.color, modifier = Modifier.size(20.dp))
    }
}

/**
 * A moment to add to a program (a talk, a break, an activity): the line icon ([icon], by [KeelIcons] name) in a gray
 * circle, the name and a hint. Thin border, and it shrinks a little when tapped.
 */
@Composable
fun KeelMomentTile(icon: String, title: String, subtitle: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val shape = RoundedCornerShape(KeelTheme.shapes.medium.dp)
    val press = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .pressScale(press)
            .clip(shape)
            .background(colors.surface.color)
            .border(1.dp, colors.border.color, shape)
            .clickable(interactionSource = press, indication = LocalIndication.current, role = Role.Button, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(colors.surfaceSecondary.color), contentAlignment = Alignment.Center) {
            KeelIcons.named(icon)?.let {
                Icon(it, contentDescription = null, tint = colors.textPrimary.color, modifier = Modifier.size(20.dp))
            }
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, style = KeelTheme.typography.titleSmall, color = colors.textPrimary.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
