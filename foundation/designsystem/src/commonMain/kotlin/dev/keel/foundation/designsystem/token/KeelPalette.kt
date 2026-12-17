package dev.keel.foundation.designsystem.token

import dev.keel.foundation.common.AppIdentity

/**
 * Level 1: primitives. The brand colors as they are, named for what they are, not for their use.
 * No screen or component uses them directly: they always go through [KeelColors].
 *
 * Neutral on purpose: untinted grays and the brand's two colors, which are not written here but in
 * `identity.properties` (`brand.color` and `brand.accent`). A project changes its look there; if it wants other grays or
 * other status colors, it changes the ones in this file.
 */
object KeelPalette {
    // The brand (identity.properties)
    val Brand = ColorValue.parse(AppIdentity.BRAND_COLOR) ?: ColorValue(0xFF1E2128) // brand background, primary action
    val Accent = ColorValue.parse(AppIdentity.BRAND_ACCENT) ?: ColorValue(0xFF8AB4FF) // the logo, what is highlighted over the brand
    val AccentDeep = Accent.mix(ColorValue(0xFF111418), 0.55f) // accent text over light (labels)

    // Light theme
    val Ink = ColorValue(0xFF111418) // titles and text
    val Porcelain = ColorValue(0xFFF5F5F6) // background
    val White = ColorValue(0xFFFFFFFF) // surfaces
    val Slate = ColorValue(0xFF565B64) // secondary text
    val Cloud = ColorValue(0xFFE9EAED) // secondary surface, progress tracks
    val Line = ColorValue(0xFFD9DBDF) // borders and dividers

    // Dark theme
    val Night = ColorValue(0xFF101114) // background
    val Dusk = ColorValue(0xFF1B1D22) // surfaces
    val Twilight = ColorValue(0xFF2C2F36) // secondary surface and borders
    val Daylight = ColorValue(0xFFF0F1F3) // text
    val Mist = ColorValue(0xFFA9ADB5) // secondary text

    // Reactions ("like", saved): an amber that does not depend on the brand.
    val Amber = ColorValue(0xFFE2B864)

    // Campaigns
    val Teal = ColorValue(0xFF0B6E79) // campaign background (light)
    val TealDeep = ColorValue(0xFF073B42) // campaign background (dark), text over gold
    val Water = ColorValue(0xFF3FB8C4) // decorative strokes, never text
    val Gold = ColorValue(0xFFE9C46A) // campaign button and highlighted word

    // Streak · the glow that comes out of the flame when today already counted (at the center; it fades toward the background)
    val Dawn = ColorValue(0xFFF6DFA6) // golden glow (light theme)
    val Hearth = ColorValue(0xFF5C4521) // ember (dark theme)

    // Statuses
    val Red600 = ColorValue(0xFFB3261E)
    val Red200 = ColorValue(0xFFF2B8B5)
    val Green600 = ColorValue(0xFF2E7D5B)
    val Green200 = ColorValue(0xFF9FD8BC)

    // The pieces of the `pieces` motif: the coral circle and the mint triangle, next to the gold square.
    val PieceCoral = ColorValue(0xFFFF8A65)
    val PieceMint = ColorValue(0xFF7FD8BE)

    // The covers' tones (`HeroTones`): their gradient (dark → light) and the light tone of their motif, next to the
    // gold.
    val DawnNight = ColorValue(0xFF2A1B4D) // Dawn: the night…
    val DawnLight = ColorValue(0xFFB4553A) // …and the first light
    val DawnPeach = ColorValue(0xFFFFC9A0) // the rising sun
}
