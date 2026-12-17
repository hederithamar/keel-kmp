package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.motion.KeelCrossfade
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.designsystem.theme.darkColors

/*
 * A row with a cover: the tall cover in its color family (48 × 58), the type in its ink ("ORDERS", "9:00 ·
 * DOWNTOWN"), the title, the detail and the text action pinned to the right ("Continue ›", "Open ›"). A finished item says
 * "✓ Done" in the family color and the cover drops to 45 %. The whole row is tappable. In the light theme it has no tint; in
 * the dark theme it is tinted with its family's (at 70 %).
 */

/** The height of the row's cover. */
private val CoverWidth = 48.dp
private val CoverHeight = 58.dp
private val SlimCover = 40.dp

/**
 * A row with a cover. [family] gives the cover and the colors; without it, the cover is the square with [icon].
 * An [actionLabel] without "›" gets one appended; with [done], the action is "✓ Done". [tag] is its testTag. [slim]: the thin row
 * (small 40 cover, less spacing), for something secondary under something else (what you opened last).
 */
@Composable
fun KeelTypeRow(
    title: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    family: ColorFamily? = null,
    eyebrow: String? = null,
    detail: String? = null,
    actionLabel: String? = null,
    done: Boolean = false,
    icon: String? = null,
    tag: String? = null,
    tinted: Boolean = true,
    slim: Boolean = false,
) {
    val colors = KeelTheme.colors
    val dark = isDarkTheme()
    val press = remember { MutableInteractionSource() }
    val ink = family?.ink() ?: colors.textAccent.color
    Row(
        modifier
            .fillMaxWidth()
            .then(if (dark && tinted && family != null) Modifier.background(family.darkTint.copy(alpha = 0.7f)) else Modifier)
            .then(if (onClick != null) Modifier.clickable(interactionSource = press, indication = LocalIndication.current, role = Role.Button, onClick = onClick) else Modifier)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .padding(horizontal = Spacing.m - 4.dp, vertical = if (slim) Spacing.s else Spacing.s + 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m - 4.dp),
    ) {
        val cover = (if (slim) Modifier.size(SlimCover) else Modifier.size(CoverWidth, CoverHeight)).clip(RoundedCornerShape(if (slim) 8.dp else 10.dp)).alpha(if (done) 0.45f else 1f)
        if (family != null) {
            KeelFamilyArt(family, cover)
        } else {
            Box(cover.background(colors.surfaceSecondary.color), contentAlignment = Alignment.Center) {
                KeelIcons.named(icon)?.let { Icon(it, contentDescription = null, tint = colors.actionPrimary.color, modifier = Modifier.size(22.dp)) }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            eyebrow?.takeIf { it.isNotBlank() }?.let { KeelEyebrow(it, color = ink) }
            Text(title, style = KeelTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
            detail?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        // What changes later (you already finished it) changes in place with a crossfade; the checkmark is drawn.
        KeelCrossfade(targetState = done) { isDone ->
            if (isDone) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    val color = doneColor(family)
                    KeelAnimatedCheckSmall(color)
                    Text(Texts.Design.completed, style = KeelTheme.typography.labelLarge, color = color, maxLines = 1)
                }
            } else actionLabel?.takeIf { it.isNotBlank() }?.let { label ->
                Text(if (label.endsWith("›")) label else "$label ›", style = KeelTheme.typography.labelLarge, color = ink, maxLines = 1)
            }
        }
    }
}

/** The divider between rows of a card: it starts where the text starts (after the cover). */
@Composable
fun KeelTypeRowDivider(modifier: Modifier = Modifier) {
    Box(modifier.padding(start = Spacing.m - 4.dp + CoverWidth + Spacing.m - 4.dp).fillMaxWidth().height(1.dp).background(KeelTheme.colors.border.color))
}

/** The white card that groups rows (with a border, 16 corners). */
@Composable
fun KeelTypeRowCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(KeelTheme.shapes.large.dp)
    Column(modifier.fillMaxWidth().clip(shape).background(KeelTheme.colors.surface.color).border(1.dp, KeelTheme.colors.border.color, shape)) { content() }
}

@Composable
private fun KeelAnimatedCheckSmall(color: Color) {
    dev.keel.foundation.designsystem.motion.KeelAnimatedCheck(color, Modifier.size(14.dp), strokeWidth = 2.dp)
}

/** "✓ Done" goes in the family's bright color (in dark, its ink). */
@Composable @ReadOnlyComposable
private fun doneColor(family: ColorFamily?): Color = when {
    family == null -> KeelTheme.colors.success.color
    isDarkTheme() -> family.darkInk
    else -> family.bright
}
