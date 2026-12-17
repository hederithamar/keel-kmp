package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.designsystem.token.GlassStyle
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/*
 * The only place in the project that knows Haze. Features only see GlassState and glassSource;
 * if we change libraries tomorrow (or Compose gets native background blur), only this file changes.
 */

/** Connects the content that gets blurred (the source) with the glass components that sit on top of it. */
@Stable
class GlassState internal constructor(internal val haze: HazeState)

/**
 * The glass state of a screen: shared by the content behind it (`glassSource`) and the bars that blur it. One per
 * screen.
 */
@Composable
fun rememberGlassState(): GlassState {
    val haze = rememberHazeState()
    return remember(haze) { GlassState(haze) }
}

/** Marks the content that will look blurred behind the glass components (e.g. the list). */
fun Modifier.glassSource(state: GlassState): Modifier = hazeSource(state.haze)

/** Translates the token into a Haze style. It is remembered per token: it changes only if the theme changes. */
@Composable
internal fun rememberHazeBlurStyle(style: GlassStyle): HazeBlurStyle = remember(style) {
    HazeBlurStyle {
        blurRadius(style.blurRadius.dp)
        noiseFactor(style.noise)
        colorEffects(listOf(HazeColorEffect.tint(style.tint.color)))
        // Without blur (Android < 12) Haze paints this translucent scrim.
        fallbackColorEffect(HazeColorEffect.tint(style.fallback.color))
    }
}

internal fun Modifier.glassEffect(state: GlassState, style: HazeBlurStyle): Modifier =
    hazeBlur(input = HazeInput.Sources(state.haze), style = style)

/** Which glass style to use (see [dev.keel.foundation.designsystem.token.GlassTokens]). */
enum class GlassKind { Bar, Overlay }

/**
 * Glass container for building custom bars (e.g. a header that grows and compacts).
 * Blurs whatever is marked with [glassSource] using the same [GlassState].
 */
@Composable
fun KeelGlassSurface(
    glass: GlassState,
    modifier: Modifier = Modifier,
    kind: GlassKind = GlassKind.Bar,
    /** Glass opacity (0..1). It is read on every frame without recomposing: ideal for tying it to scroll. */
    opacity: () -> Float = { 1f },
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = KeelTheme.glass
    val token = if (kind == GlassKind.Bar) tokens.bar else tokens.overlay
    val currentOpacity by rememberUpdatedState(opacity)
    val style = remember(token) {
        HazeBlurStyle {
            blurRadius(token.blurRadius.dp)
            noiseFactor(token.noise)
            colorEffects(listOf(HazeColorEffect.tint(token.tint.color)))
            fallbackColorEffect(HazeColorEffect.tint(token.fallback.color))
            alpha(currentOpacity())
        }
    }
    Column(modifier = modifier.glassEffect(glass, style), content = content)
}

/**
 * Blurs its own content according to [progress] (0 = sharp, 1 = maximum blur), reading the value on every frame
 * without recomposing. Used for the hero that stays fixed behind while the content covers it.
 */
@Composable
fun Modifier.progressiveBlur(progress: () -> Float, maxRadius: Int = 28): Modifier {
    val veil = KeelTheme.colors.background.color
    val currentProgress by rememberUpdatedState(progress)
    val style = remember(veil, maxRadius) {
        HazeBlurStyle {
            val p = currentProgress().coerceIn(0f, 1f)
            blurRadius((maxRadius * p).dp)
            noiseFactor(0f)
            colorEffects(listOf(HazeColorEffect.tint(veil.copy(alpha = 0.3f * p))))
            // Without blur (Android < 12) it is only veiled with the background color.
            fallbackColorEffect(HazeColorEffect.tint(veil.copy(alpha = 0.7f * p)))
        }
    }
    return hazeBlur(input = HazeInput.Content, style = style)
}

/**
 * Glass footer that blurs more and more toward the bottom (from sharp at the top to full blur at the bottom).
 * It goes behind the floating bars so the content "sinks" as it passes underneath.
 * [height] is the visible part above the system navigation bar; the inset is added on its own.
 */
@Composable
fun KeelBottomBlur(glass: GlassState, height: Dp, modifier: Modifier = Modifier) {
    val token = KeelTheme.glass.bar
    val veil = KeelTheme.colors.background.color
    val style = remember(token, veil) {
        HazeBlurStyle {
            blurRadius(token.blurRadius.dp)
            noiseFactor(0f)
            colorEffects(listOf(HazeColorEffect.tint(veil.copy(alpha = 0.6f))))
            fallbackColorEffect(HazeColorEffect.tint(veil.copy(alpha = 0.9f)))
            progressive(HazeProgressive.verticalGradient(startIntensity = 0f, endIntensity = 1f))
        }
    }
    Box(modifier.glassEffect(glass, style).windowInsetsPadding(WindowInsets.navigationBars).height(height))
}
