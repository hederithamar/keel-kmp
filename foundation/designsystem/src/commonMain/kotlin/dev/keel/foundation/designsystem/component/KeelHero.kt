package dev.keel.foundation.designsystem.component

import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.motion.rememberCountUp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.keel.foundation.designsystem.model.HeroModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.designsystem.token.ComponentTokens

/**
 * Entry banner of a screen: brand gradient with the background art and the texts
 * on a glass panel that blurs that background. It is a single block per screen, never a list cell.
 */
@Composable
fun KeelHero(model: HeroModel, modifier: Modifier = Modifier) {
    val tokens = ComponentTokens.hero(KeelTheme.colors)
    val shape = RoundedCornerShape(KeelTheme.shapes.large.dp)
    val heroGlass = rememberGlassState()
    val glassStyle = rememberHazeBlurStyle(KeelTheme.glass.overlay)

    Box(modifier = modifier.fillMaxWidth().height(184.dp).clip(shape)) {
        // Background (what gets blurred): gradient + large off-center art.
        Box(
            modifier = Modifier
                .matchParentSize()
                .glassSource(heroGlass)
                .background(Brush.linearGradient(listOf(tokens.gradientStart.color, tokens.gradientEnd.color))),
        ) {
            model.artwork?.let {
                Text(
                    text = it,
                    fontSize = 120.sp,
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 16.dp, y = (-12).dp),
                )
            }
        }

        // Glass panel with the texts.
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .glassEffect(heroGlass, glassStyle)
                .padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            model.eyebrow?.let {
                Text(it, style = KeelTheme.typography.labelLarge, color = tokens.content.color.copy(alpha = 0.85f))
            }
            Text(model.title, style = KeelTheme.typography.headlineSmall, color = tokens.content.color)
            Box(
                Modifier
                    .width(32.dp)
                    .height(3.dp)
                    .background(tokens.accent.color, RoundedCornerShape(2.dp)),
            )
            model.subtitle?.let {
                Text(it, style = KeelTheme.typography.bodyMedium, color = tokens.content.color.copy(alpha = 0.85f))
            }
        }
    }
}

/** The progress a journey [KeelHero] shows: [done] of [total] steps and, optionally, the streak already worded. */
data class HeroProgress(val done: Int, val total: Int, val streak: String? = null)

/**
 * Hero of a journey (this week's): brand gradient edge to edge, no glass panel,
 * with the progress bar and the streak. `extraLarge` radius and padding 20.
 */
@Composable
fun KeelHero(eyebrow: String, title: String, subtitle: String?, progress: HeroProgress, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val tokens = ComponentTokens.hero(colors)
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(KeelTheme.shapes.extraLarge.dp))
            .background(Brush.linearGradient(listOf(tokens.gradientStart.color, tokens.gradientEnd.color)))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        KeelEyebrow(eyebrow, color = colors.brandAccent.color)
        Text(title, style = KeelTheme.typography.headlineLarge, color = tokens.content.color)
        subtitle?.let { Text(it, style = KeelTheme.typography.bodyMedium, color = tokens.content.color.copy(alpha = 0.85f)) }
        Row(Modifier.padding(top = Spacing.xs), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val total = progress.total.coerceAtLeast(1)
            KeelProgressTrack(progress.done / total.toFloat(), colors.brandAccent.color, tokens.content.color.copy(alpha = 0.18f), Modifier.weight(1f), height = 6.dp)
            Text(Texts.Design.progress(rememberCountUp(progress.done), progress.total), style = KeelTheme.typography.labelMedium, color = tokens.content.color)
        }
        progress.streak?.let {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(KeelIcons.Flame, contentDescription = null, tint = colors.brandAccent.color, modifier = Modifier.size(16.dp))
                Text(it, style = KeelTheme.typography.labelMedium, color = tokens.content.color)
            }
        }
    }
}
