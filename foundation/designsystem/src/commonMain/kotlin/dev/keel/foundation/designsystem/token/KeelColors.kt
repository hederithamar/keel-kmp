package dev.keel.foundation.designsystem.token

import kotlinx.serialization.Serializable

/**
 * Level 2: semantic tokens. They say the role, not the color.
 * Components only read these roles. Changing which primitive each role points to
 * is the redesign: screens do not notice.
 *
 * It is serializable so a theme can come from the server. If a field is missing in the JSON,
 * the default light value is used.
 */
@Serializable
data class KeelColors(
    val actionPrimary: ColorValue = KeelPalette.Brand,
    val onActionPrimary: ColorValue = KeelPalette.White,
    val textPrimary: ColorValue = KeelPalette.Ink,
    val textSecondary: ColorValue = KeelPalette.Slate,
    /** Small labels in capitals ("YOUR BRANCH", "WHAT'S NEW"). */
    val textAccent: ColorValue = KeelPalette.AccentDeep,
    val background: ColorValue = KeelPalette.Porcelain,
    val surface: ColorValue = KeelPalette.White,
    val surfaceSecondary: ColorValue = KeelPalette.Cloud,
    val accent: ColorValue = KeelPalette.Accent,
    val onAccent: ColorValue = KeelPalette.Ink,
    val border: ColorValue = KeelPalette.Line,
    /** Brand blocks (institutional hero, vertical headers). */
    val brand: ColorValue = KeelPalette.Brand,
    val brandDeep: ColorValue = KeelPalette.Ink,
    val onBrand: ColorValue = KeelPalette.White,
    /** Label and button over [brand]: the accent in both themes. */
    val brandAccent: ColorValue = KeelPalette.Accent,
    val onBrandAccent: ColorValue = KeelPalette.Ink,
    /** Campaigns: the only place where the campaign palette appears. */
    val campaign: ColorValue = KeelPalette.Teal,
    val onCampaign: ColorValue = KeelPalette.White,
    /** Button and highlighted word of a campaign. As text, only at 24sp or larger. */
    val campaignHighlight: ColorValue = KeelPalette.Gold,
    val onCampaignHighlight: ColorValue = KeelPalette.TealDeep,
    val error: ColorValue = KeelPalette.Red600,
    val onError: ColorValue = KeelPalette.White,
    val success: ColorValue = KeelPalette.Green600,
    /** "Love it" and the streak: the heart of the stamped seal, today's day and the flame (same in both themes). */
    val reaction: ColorValue = KeelPalette.Amber,
    val onReaction: ColorValue = KeelPalette.Ink,
    /** The screen background once today's streak has been met (drawn from the flame, [dev.keel.foundation.designsystem.component.KeelStreakBackdrop]). */
    val streak: ColorValue = KeelPalette.Dawn,
) {
    companion object {
        /** Light: the brand, its accent and neutral grays. */
        val Light = KeelColors()

        /** Dark: night and dusk, with the accent as the main action. */
        val Dark = KeelColors(
            actionPrimary = KeelPalette.Accent,
            onActionPrimary = KeelPalette.Night,
            textPrimary = KeelPalette.Daylight,
            textSecondary = KeelPalette.Mist,
            textAccent = KeelPalette.Accent,
            background = KeelPalette.Night,
            surface = KeelPalette.Dusk,
            surfaceSecondary = KeelPalette.Twilight,
            accent = KeelPalette.Accent,
            onAccent = KeelPalette.Night,
            border = KeelPalette.Twilight,
            brand = KeelPalette.Dusk,
            brandDeep = KeelPalette.Night,
            onBrand = KeelPalette.Daylight,
            brandAccent = KeelPalette.Accent,
            onBrandAccent = KeelPalette.Night,
            campaign = KeelPalette.TealDeep,
            onCampaign = KeelPalette.Daylight,
            campaignHighlight = KeelPalette.Gold,
            onCampaignHighlight = KeelPalette.TealDeep,
            error = KeelPalette.Red200,
            onError = KeelPalette.Night,
            success = KeelPalette.Green200,
            streak = KeelPalette.Hearth,
        )
    }
}

/** Corner radii in dp. */
@Serializable
data class ShapeTokens(
    val small: Int = 8,
    val medium: Int = 12,
    val large: Int = 16,
    /** Heroes and campaigns. */
    val extraLarge: Int = 20,
)
