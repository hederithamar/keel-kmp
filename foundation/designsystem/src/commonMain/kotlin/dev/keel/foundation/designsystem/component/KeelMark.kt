package dev.keel.foundation.designsystem.component

import dev.keel.foundation.designsystem.theme.KeelTheme
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.designsystem.token.KeelPalette
import kotlin.math.abs

/**
 * The project's logo. It is not drawn here: its shapes are in `config/brand.toml` and its colors in
 * `identity.properties`; `python3 -I tools/brand.py` distributes them to [BrandMarkShapes], to the Android icons and to the
 * desktop one. It is drawn in a 120 box and the 15..105 area is shown.
 */
object KeelMark {
    /** The 120 box with the app icon's corners. */
    private const val PLATE = "M27 0H93A27 27 0 0 1 120 27V93A27 27 0 0 1 93 120H27A27 27 0 0 1 0 93V27A27 27 0 0 1 27 0Z"

    /** How often the loading light makes a full turn, in seconds. */
    internal const val LAP_SECONDS = 1.8f

    /** The app icon: the brand box with the logo in the accent (desktop and wherever an icon is needed). */
    val appIcon: ImageVector by lazy {
        val accent = SolidColor(KeelPalette.Accent.color)
        val icon = ImageVector.Builder(name = "app-icon", defaultWidth = 120.dp, defaultHeight = 120.dp, viewportWidth = 120f, viewportHeight = 120f)
            .addPath(PathParser().parsePathString(PLATE).toNodes(), fill = SolidColor(KeelPalette.Brand.color))
        BrandMarkShapes.all.forEach { icon.addPath(PathParser().parsePathString(it.path).toNodes(), fill = accent, fillAlpha = it.alpha) }
        icon.build()
    }

    /**
     * How solid shape [index] of [count] is when the loading light is at [phase] (0..1 per turn): its
     * [base] and, as the light passes over it, up to 1. The light covers a shape and a half, so one is always lighting up.
     */
    internal fun litAlpha(base: Float, index: Int, count: Int, phase: Float): Float {
        if (count == 0) return base
        val away = abs(phase * count - index).let { minOf(it, count - it) }
        val glow = (1f - away / 1.5f).coerceIn(0f, 1f)
        return base + (1f - base) * glow * glow * (3f - 2f * glow)
    }
}

/**
 * The logo in [color]. With [loading], a light runs through its shapes one after another (the faint ones light up and return to their
 * tone), so it starts out the same as the still logo of the system launch. With animations off, it stays
 * still.
 */
@Composable
fun KeelMarkIcon(
    color: Color,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
) {
    val shapes = remember { BrandMarkShapes.all.map { PathParser().parsePathString(it.path).toPath() to it.alpha } }
    val phase = sharedLoadingPhase
    val animate = loading && KeelTheme.motion.animates
    if (animate) {
        LaunchedEffect(Unit) {
            var last = 0L
            while (true) {
                withFrameNanos { now ->
                    if (last != 0L) {
                        val dt = ((now - last) / 1e9f).coerceAtMost(0.05f)
                        phase.floatValue = (phase.floatValue + dt / KeelMark.LAP_SECONDS) % 1f
                    }
                    last = now
                }
            }
        }
    }
    Canvas(modifier) {
        val unit = size.minDimension / 90f
        translate(left = (size.width - 90f * unit) / 2f - 15f * unit, top = (size.height - 90f * unit) / 2f - 15f * unit) {
            scale(unit, unit, pivot = Offset.Zero) {
                shapes.forEachIndexed { i, (path, base) ->
                    drawPath(path, color, alpha = if (animate) KeelMark.litAlpha(base, i, shapes.size, phase.floatValue) else base)
                }
            }
        }
    }
}

/** Where the loading light is, shared: the launch splash and the sign-in one continue the same turn without jumps. */
private val sharedLoadingPhase = mutableFloatStateOf(0f)

/**
 * The brand splash: plain `brand` background (same as the system launch, so the handoff goes unnoticed) and the
 * logo of [SplashMarkSize] centered ([SplashMarkY]). The system launch (Android and iOS) draws the same
 * logo in the same place and size, so it shows from the first instant and does not jump at the handoff. Below, [label]
 * (the phase) or [below] (e.g. an error with "Retry"), without moving the logo.
 */
@Composable
fun KeelBrandSplash(
    modifier: Modifier = Modifier,
    loading: Boolean = true,
    label: String? = null,
    below: (@Composable () -> Unit)? = null,
) {
    val colors = dev.keel.foundation.designsystem.theme.KeelTheme.colors
    LightStatusBarIcons(enabled = true)
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier.fillMaxSize().background(colors.brand.color),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        // From the center (50 %) to [SplashMarkY]: the logo and what is below rise together.
        val lift = maxHeight * (SplashMarkY - 0.5f)
        // On leaving (the app is ready), the logo comes a little closer and fades; the background stays firm underneath.
        val leaving = LocalSplashLeaving.current
        val out by androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (leaving) 1f else 0f,
            animationSpec = androidx.compose.animation.core.tween(240, easing = androidx.compose.animation.core.FastOutLinearInEasing),
            label = "splash-leave", // fixed-text: animation name for tooling, never shown
        )
        KeelMarkIcon(
            color = colors.brandAccent.color,
            loading = loading,
            modifier = Modifier.offset(y = lift).size(SplashMarkSize).graphicsLayer {
                alpha = 1f - out
                scaleX = 1f + 0.12f * out
                scaleY = 1f + 0.12f * out
            },
        )
        androidx.compose.foundation.layout.Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .offset(y = lift + SplashMarkSize / 2 + 28.dp)
                .align(androidx.compose.ui.Alignment.Center)
                .graphicsLayer { alpha = 1f - out },
            contentAlignment = androidx.compose.ui.Alignment.TopCenter,
        ) {
            when {
                below != null -> below()
                // One leaves and then the other enters (never both overlapping halfway).
                label != null -> androidx.compose.animation.AnimatedContent(
                    targetState = label,
                    transitionSpec = {
                        androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(180, delayMillis = 180)) togetherWith
                            androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180))
                    },
                    label = "splash-label", // fixed-text: animation name for tooling, never shown
                ) { text ->
                    // Each text centered across the full width: when the phase changes they do not shift.
                    androidx.compose.material3.Text(
                        text = text,
                        style = dev.keel.foundation.designsystem.theme.KeelTheme.typography.labelMedium,
                        color = colors.brandAccent.color.copy(alpha = 0.85f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/**
 * The splash is leaving (the screen that shows it exits the navigation): whoever registers the route provides it with the
 * state of its transition, and the splash animates the logo's exit.
 */
val LocalSplashLeaving = androidx.compose.runtime.compositionLocalOf { false }

/**
 * The splash logo's size (also on a cold start: the system launch, on Android and iOS, only paints
 * the background and this splash places the logo).
 */
val SplashMarkSize = 84.dp

/**
 * Where the logo's center sits on the splash, as a fraction of the height: centered (0.5), the same as the system
 * launch on Android and iOS, which already draw it from the first instant. Higher up,
 * the system does not draw it and a few seconds of background only show.
 */
const val SplashMarkY = 0.5f

/**
 * While [enabled], the status bar icons (clock, battery) are light: for screens with a dark background
 * behind the bar (the hub banner, the splash). When it stops being enabled, what the app had comes back.
 */
@Composable
expect fun LightStatusBarIcons(enabled: Boolean)
