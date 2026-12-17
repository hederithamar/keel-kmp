package dev.keel.foundation.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import dev.keel.foundation.common.MotionPreference
import dev.keel.foundation.designsystem.motion.KeelMotion
import dev.keel.foundation.designsystem.motion.LocalKeelMotion
import dev.keel.foundation.designsystem.motion.ProvideMotion
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.token.ColorValue
import dev.keel.foundation.designsystem.token.GlassTokens
import dev.keel.foundation.designsystem.token.KeelColors
import dev.keel.foundation.designsystem.token.KeelThemeSpec
import dev.keel.foundation.designsystem.token.ShapeTokens

/** Bridge between the token (data) and Compose. */
val ColorValue.color: Color get() = Color(argb)

val LocalKeelColors = staticCompositionLocalOf { KeelColors.Light }
val LocalKeelShapes = staticCompositionLocalOf { ShapeTokens() }
val LocalKeelGlass = staticCompositionLocalOf { GlassTokens.Light }
private val LocalKeelSpec = staticCompositionLocalOf { KeelThemeSpec.Default }

/**
 * The app theme. It receives the theme as data ([KeelThemeSpec]): the brand palette by default,
 * or one that arrives from the server. It exposes the semantic roles with CompositionLocal and also
 * feeds MaterialTheme, so that Scaffold, Snackbar, etc. follow the same palette.
 */
@Composable
fun KeelTheme(
    spec: KeelThemeSpec = KeelThemeSpec.Default,
    darkTheme: Boolean = isSystemInDarkTheme(),
    motion: MotionPreference = MotionPreference.Auto,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) spec.dark else spec.light
    val colorScheme = remember(colors, darkTheme) { colors.toMaterialColorScheme(darkTheme) }
    val shapes = remember(spec.shapes) {
        Shapes(
            small = RoundedCornerShape(spec.shapes.small.dp),
            medium = RoundedCornerShape(spec.shapes.medium.dp),
            large = RoundedCornerShape(spec.shapes.large.dp),
            extraLarge = RoundedCornerShape(spec.shapes.extraLarge.dp),
        )
    }
    val serif = rememberLiterata()
    val sans = rememberInter()
    val typography = remember(sans) { keelTypography(sans) }
    val textStyles = remember(serif, sans) { keelTextStyles(serif, sans) }
    CompositionLocalProvider(
        LocalKeelColors provides colors,
        LocalKeelTextStyles provides textStyles,
        LocalKeelShapes provides spec.shapes,
        LocalKeelGlass provides if (darkTheme) spec.darkGlass else spec.lightGlass,
        LocalKeelSpec provides spec,
    ) {
        ProvideMotion(motion) {
            // Images with a dark version follow the app's theme, not the phone's.
            ResourceTheme(darkTheme) {
                MaterialTheme(
                    colorScheme = colorScheme,
                    typography = typography,
                    shapes = shapes,
                    content = content,
                )
            }
        }
    }
}

/**
 * A screen that is always dark inside the app (e.g. watching a stream, like a cinema): the dark colors of the same
 * theme, without changing the motion level or anything else.
 */
@Composable
fun KeelDarkTheme(content: @Composable () -> Unit) {
    val spec = LocalKeelSpec.current
    val colorScheme = remember(spec.dark) { spec.dark.toMaterialColorScheme(true) }
    CompositionLocalProvider(LocalKeelColors provides spec.dark, LocalKeelGlass provides spec.darkGlass) {
        ResourceTheme(dark = true) {
            MaterialTheme(colorScheme = colorScheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes, content = content)
        }
    }
}

/** The active theme's dark colors, for a piece that "lights up" inside a light screen (the completed streak). */
val KeelTheme.darkColors: KeelColors
    @Composable @ReadOnlyComposable get() = LocalKeelSpec.current.dark

/** Access to the tokens from any composable: `KeelTheme.colors.textSecondary.color`. */
object KeelTheme {
    val colors: KeelColors
        @Composable @ReadOnlyComposable get() = LocalKeelColors.current

    val shapes: ShapeTokens
        @Composable @ReadOnlyComposable get() = LocalKeelShapes.current

    val glass: GlassTokens
        @Composable @ReadOnlyComposable get() = LocalKeelGlass.current

    val typography: Typography
        @Composable @ReadOnlyComposable get() = MaterialTheme.typography

    /** How much the app moves and its motion tokens (see `motion/`). */
    val motion: KeelMotion
        @Composable @ReadOnlyComposable get() = LocalKeelMotion.current

    /** Own styles (eyebrow, sectionTitle, reading, quote). */
    val text: KeelTextStyles
        @Composable @ReadOnlyComposable get() = LocalKeelTextStyles.current
}

private fun KeelColors.toMaterialColorScheme(dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = actionPrimary.color,
        onPrimary = onActionPrimary.color,
        primaryContainer = surfaceSecondary.color,
        onPrimaryContainer = textPrimary.color,
        secondary = accent.color,
        onSecondary = onAccent.color,
        secondaryContainer = surfaceSecondary.color,
        onSecondaryContainer = textPrimary.color,
        background = background.color,
        onBackground = textPrimary.color,
        surface = surface.color,
        onSurface = textPrimary.color,
        surfaceVariant = surfaceSecondary.color,
        onSurfaceVariant = textSecondary.color,
        surfaceContainerLowest = surface.color,
        surfaceContainerLow = surface.color,
        surfaceContainer = surface.color,
        surfaceContainerHigh = surfaceSecondary.color,
        surfaceContainerHighest = surfaceSecondary.color,
        outline = border.color,
        outlineVariant = border.color,
        error = error.color,
        onError = onError.color,
    )
}
