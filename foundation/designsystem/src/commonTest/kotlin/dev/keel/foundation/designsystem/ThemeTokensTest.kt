package dev.keel.foundation.designsystem

import dev.keel.foundation.common.AppIdentity
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.token.ColorValue
import dev.keel.foundation.designsystem.token.ComponentTokens
import dev.keel.foundation.designsystem.token.GlassTokens
import dev.keel.foundation.designsystem.token.KeelColors
import dev.keel.foundation.designsystem.token.KeelPalette
import dev.keel.foundation.designsystem.token.KeelThemeSpec
import dev.keel.foundation.designsystem.token.KeelThemeSpecParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ThemeTokensTest {

    @Test
    fun brandPaletteMapsToSemanticRoles() {
        val c = KeelColors.Light
        assertEquals(AppIdentity.BRAND_COLOR, c.actionPrimary.hex)
        assertEquals("#111418", c.textPrimary.hex)
        assertEquals("#565B64", c.textSecondary.hex)
        assertEquals(KeelPalette.AccentDeep, c.textAccent)
        assertEquals("#F5F5F6", c.background.hex)
        assertEquals("#FFFFFF", c.surface.hex)
        assertEquals(AppIdentity.BRAND_ACCENT, c.accent.hex)
        assertEquals("#D9DBDF", c.border.hex)
        assertEquals("#0B6E79", c.campaign.hex)
        assertEquals("#E9C46A", c.campaignHighlight.hex)
    }

    @Test
    fun darkThemeIsTheNightPalette() {
        val c = KeelColors.Dark
        assertEquals("#101114", c.background.hex)
        assertEquals("#1B1D22", c.surface.hex)
        assertEquals(AppIdentity.BRAND_ACCENT, c.actionPrimary.hex)
        assertEquals("#101114", c.onActionPrimary.hex)
        assertEquals("#F0F1F3", c.textPrimary.hex)
        assertEquals("#073B42", c.campaign.hex)
    }

    @Test
    fun textMeetsContrastInBothThemes() {
        for (c in listOf(KeelColors.Light, KeelColors.Dark)) {
            assertTrue(contrast(c.textPrimary, c.background) >= 4.5)
            assertTrue(contrast(c.textSecondary, c.background) >= 4.5)
            assertTrue(contrast(c.textSecondary, c.surface) >= 4.5)
            assertTrue(contrast(c.textAccent, c.surface) >= 4.5)
            assertTrue(contrast(c.onActionPrimary, c.actionPrimary) >= 4.5)
            assertTrue(contrast(c.onCampaign, c.campaign) >= 4.5)
            assertTrue(contrast(c.onCampaignHighlight, c.campaignHighlight) >= 4.5)
            assertTrue(contrast(c.onBrand, c.brand) >= 4.5)
            assertTrue(contrast(c.brandAccent, c.brand) >= 4.5)
            assertTrue(contrast(c.onBrandAccent, c.brandAccent) >= 4.5)
        }
    }

    private fun contrast(a: ColorValue, b: ColorValue): Double {
        fun lum(v: ColorValue): Double {
            fun ch(shift: Int): Double {
                val x = ((v.argb shr shift) and 0xFF) / 255.0
                return if (x <= 0.03928) x / 12.92 else kotlin.math.exp(2.4 * kotlin.math.ln((x + 0.055) / 1.055))
            }
            return 0.2126 * ch(16) + 0.7152 * ch(8) + 0.0722 * ch(0)
        }
        val (hi, lo) = listOf(lum(a), lum(b)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test
    fun parsesHexColors() {
        assertEquals(ColorValue(0xFF0F2B49), ColorValue.parse("#0F2B49"))
        assertEquals(ColorValue(0x800F2D56), ColorValue.parse("800f2d56"))
        assertEquals("#800F2D56", ColorValue(0x800F2D56).hex)
        assertNull(ColorValue.parse("#12"))
        assertNull(ColorValue.parse("#-12345"))
        assertNull(ColorValue.parse("azul"))
    }

    @Test
    fun defaultSpecRoundTripsThroughJson() {
        val json = KeelThemeSpecParser.encode(KeelThemeSpec.Default)
        assertEquals(KeelThemeSpec.Default, KeelThemeSpecParser.parse(json))
    }

    @Test
    fun remoteThemeOverridesOnlyWhatItSends() {
        val spec = KeelThemeSpecParser.parse(
            """{"light":{"actionPrimary":"#1B5E20","futureToken":"#000000"},"newField":true}""",
        )
        assertEquals("#1B5E20", spec.light.actionPrimary.hex)
        assertEquals(KeelColors.Light.textPrimary, spec.light.textPrimary)
        assertEquals(KeelColors.Dark, spec.dark)
    }

    @Test
    fun invalidOrNewerThemeFallsBackToDefault() {
        assertEquals(KeelThemeSpec.Default, KeelThemeSpecParser.parse("no es json"))
        assertEquals(KeelThemeSpec.Default, KeelThemeSpecParser.parse("""{"light":{"accent":"rojo"}}"""))
        assertEquals(KeelThemeSpec.Default, KeelThemeSpecParser.parse("""{"schemaVersion":99}"""))
    }

    @Test
    fun componentTokensFollowSemanticRoles() {
        val redesign = KeelColors.Light.copy(actionPrimary = KeelPalette.Amber)
        assertEquals(KeelPalette.Amber, ComponentTokens.button(ButtonStyle.Primary, redesign).container)
        assertEquals(KeelPalette.Amber, ComponentTokens.button(ButtonStyle.Secondary, redesign).border)
        assertEquals(redesign.border, ComponentTokens.card(redesign).border)
    }

    @Test
    fun glassTokensDeriveFromPaletteWithAlpha() {
        assertEquals("#B8FFFFFF", KeelPalette.White.withAlpha(0.72f).hex)
        assertEquals("#0F2B49", ColorValue(0xFF0F2B49).withAlpha(1f).hex)
        // mix: 0 is this color, 1 the other, and halfway it ends up in between.
        assertEquals("#000000", ColorValue(0xFF000000).mix(ColorValue(0xFFFFFFFF), 0f).hex)
        assertEquals("#FFFFFF", ColorValue(0xFF000000).mix(ColorValue(0xFFFFFFFF), 1f).hex)
        assertEquals("#808080", ColorValue(0xFF000000).mix(ColorValue(0xFFFFFFFF), 0.5f).hex)
        val bar = GlassTokens.Light.bar
        // The fallback (without blur) must cover more than the tint so the text stays readable.
        assertTrue((bar.fallback.argb ushr 24) > (bar.tint.argb ushr 24))
        assertEquals(KeelPalette.White.argb and 0xFFFFFF, bar.tint.argb and 0xFFFFFF)
    }

    @Test
    fun remoteThemeCanTuneGlass() {
        val spec = KeelThemeSpecParser.parse("""{"lightGlass":{"bar":{"blurRadius":8,"tint":"#80FFFFFF","fallback":"#F0FFFFFF"},"overlay":{"blurRadius":20,"tint":"#590F2D56","fallback":"#C70F2D56"}}}""")
        assertEquals(8, spec.lightGlass.bar.blurRadius)
        assertEquals(GlassTokens.Dark, spec.darkGlass)
        assertEquals(KeelThemeSpec.Default, KeelThemeSpecParser.parse(KeelThemeSpecParser.encode(KeelThemeSpec.Default)))
    }
}
