package dev.keel.foundation.designsystem.component

import dev.keel.foundation.designsystem.token.KeelPalette
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.designsystem.theme.KeelTheme

/**
 * The icon of an app destination in launcher-style grids ("All"): a rounded square with a diagonal gradient of the
 * destination's color (light at the top left, dark at the bottom right) and its line icon in white. The color comes
 * from [icon] ([DestinationColors]: the same destination looks the same in every section) or from [background] if the
 * server sends it (a vertical's identity).
 *
 * The colors are each destination's identity (like those of a logo), not theme roles: that is why they live here and
 * not in `KeelColors`, and they look the same in light and dark mode (the icon is white on all of them).
 */
@Composable
fun KeelAppIcon(icon: String?, modifier: Modifier = Modifier, background: Color? = null, size: Dp = 56.dp) {
    val base = background ?: DestinationColors[icon] ?: DefaultDestination
    Box(
        modifier.size(size).clip(RoundedCornerShape(size * 0.29f))
            // Diagonal: light at the top left, dark at the bottom right (gives depth, like badges).
            .background(
                Brush.linearGradient(
                    listOf(lerp(base, Color.White, 0.30f), base, lerp(base, Color.Black, 0.18f)),
                    start = Offset.Zero,
                    end = Offset.Infinite,
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        KeelIcons.named(icon)?.let { Icon(it, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.46f)) }
    }
}

/** A destination's color by its icon (the one for [KeelAppIcon]); the brand color if it has none of its own. */
internal fun destinationColor(icon: String?): Color = DestinationColors[icon] ?: DefaultDestination

/** Background and text of a badge (a number) in a destination's color. */
internal data class DestinationBadgeColors(val background: Color, val text: Color)

/**
 * The badge in the destination's light tone (in dark, a veil of the same color) and the number in its strong tone. With
 * [onBrand] (over the brand card), a veil of the color and the number lightened. Used by the "back to" of
 * [KeelShortcutCards].
 */
@Composable
internal fun destinationBadgeColors(icon: String?, onBrand: Boolean = false): DestinationBadgeColors {
    val base = destinationColor(icon)
    val dark = KeelTheme.colors.surface.color.luminance() < 0.5f
    return when {
        onBrand || dark -> DestinationBadgeColors(base.copy(alpha = 0.32f), lerp(base, Color.White, 0.55f))
        else -> DestinationBadgeColors(lerp(base, Color.White, 0.86f), lerp(base, Color.Black, 0.25f))
    }
}

/** The brand color: for whatever has none of its own. */
private val DefaultDestination = KeelPalette.Brand.color

/** The color of each destination by its icon. A muted family, so they coexist with any brand. */
private val DestinationColors = mapOf(
    "book" to Color(0xFF2F6DB5),
    "quote" to Color(0xFFB0843A),
    "megaphone" to Color(0xFFD25F45),
    "graduation" to Color(0xFF1E5A6E),
    "puzzle" to Color(0xFFDC8530),
    "columns" to Color(0xFF4A5668),
    "flame" to Color(0xFFC2453B),
    "music" to Color(0xFF7A4FB0),
    "list" to Color(0xFF3A6B8C),
    "people" to Color(0xFF3B6FA0),
    "map" to Color(0xFF2E8B7A),
    "phone" to Color(0xFF3D8A4F),
    "person" to Color(0xFF5B6B8C),
    "bookmark" to Color(0xFFA0653A),
    "badge" to Color(0xFF6B8E3E),
    "calendar" to Color(0xFF2E8B7A),
    "bell" to Color(0xFFD25F45),
    "home" to DefaultDestination,
)
