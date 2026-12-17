package dev.keel.foundation.designsystem.token

import kotlinx.serialization.Serializable

/**
 * A glass style (glassmorphism) as data, without depending on the library that draws it.
 *
 * @property blurRadius blur in dp.
 * @property tint translucent color over the blurred content; gives the brand tone.
 * @property noise grain (0..1) that avoids the "plastic" look of the blur.
 * @property fallback translucent scrim when blur is not available (Android < 12).
 *   It must be more opaque than [tint] so the text stays legible without blur.
 */
@Serializable
data class GlassStyle(
    val blurRadius: Int,
    val tint: ColorValue,
    val noise: Float = 0.08f,
    val fallback: ColorValue,
)

/**
 * Glass styles per surface, derived from the palette. They live in the theme (light/dark)
 * and travel in [KeelThemeSpec], so they can also come from the server.
 * Use them sparingly: bars and panels over images, not in every cell of a list.
 */
@Serializable
data class GlassTokens(
    /** Top bar and floating bars over scrolling content. */
    val bar: GlassStyle,
    /** Text panel over an image or a colored hero. */
    val overlay: GlassStyle,
) {
    companion object {
        val Light = GlassTokens(
            bar = GlassStyle(
                blurRadius = 24,
                tint = KeelPalette.White.withAlpha(0.72f),
                fallback = KeelPalette.White.withAlpha(0.94f),
            ),
            overlay = GlassStyle(
                blurRadius = 20,
                tint = KeelPalette.Brand.withAlpha(0.35f),
                noise = 0.12f,
                fallback = KeelPalette.Brand.withAlpha(0.78f),
            ),
        )

        val Dark = GlassTokens(
            bar = GlassStyle(
                blurRadius = 24,
                tint = KeelPalette.Night.withAlpha(0.70f),
                fallback = KeelPalette.Night.withAlpha(0.94f),
            ),
            overlay = GlassStyle(
                blurRadius = 20,
                tint = KeelPalette.Night.withAlpha(0.45f),
                noise = 0.12f,
                fallback = KeelPalette.Night.withAlpha(0.85f),
            ),
        )
    }
}
