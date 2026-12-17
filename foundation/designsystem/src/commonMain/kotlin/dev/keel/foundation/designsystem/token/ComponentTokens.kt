package dev.keel.foundation.designsystem.token

import dev.keel.foundation.designsystem.model.ButtonStyle

/**
 * Level 3: component tokens. Each component declares which semantic role it uses for each part.
 * That way, changing for example the card border is one line here, not in every screen.
 */
object ComponentTokens {

    data class Button(val container: ColorValue, val content: ColorValue, val border: ColorValue?)

    data class TextField(
        val text: ColorValue,
        val label: ColorValue,
        val border: ColorValue,
        val focusedBorder: ColorValue,
        val error: ColorValue,
    )

    data class Card(
        val container: ColorValue,
        val border: ColorValue,
        val title: ColorValue,
        val subtitle: ColorValue,
        val leadingContainer: ColorValue,
        val trailingIcon: ColorValue,
    )

    data class Chip(val container: ColorValue, val content: ColorValue, val border: ColorValue?)

    data class TopBar(val container: ColorValue, val content: ColorValue, val divider: ColorValue)

    data class SectionHeader(val title: ColorValue, val subtitle: ColorValue, val accentBar: ColorValue)

    /** Hero: brand gradient (brand → ink; dusk → night) with light text over the glass panel. */
    data class Hero(val gradientStart: ColorValue, val gradientEnd: ColorValue, val content: ColorValue, val accent: ColorValue)

    fun button(style: ButtonStyle, c: KeelColors): Button = when (style) {
        ButtonStyle.Primary -> Button(container = c.actionPrimary, content = c.onActionPrimary, border = null)
        ButtonStyle.Secondary -> Button(container = c.background, content = c.actionPrimary, border = c.actionPrimary)
        ButtonStyle.Text -> Button(container = ColorValue.Transparent, content = c.actionPrimary, border = null)
    }

    fun textField(c: KeelColors) = TextField(
        text = c.textPrimary,
        label = c.textSecondary,
        border = c.border,
        focusedBorder = c.actionPrimary,
        error = c.error,
    )

    fun card(c: KeelColors) = Card(
        container = c.surface,
        border = c.border,
        title = c.textPrimary,
        subtitle = c.textSecondary,
        leadingContainer = c.surfaceSecondary,
        trailingIcon = c.accent,
    )

    fun chip(selected: Boolean, c: KeelColors) = if (selected) {
        Chip(container = c.actionPrimary, content = c.onActionPrimary, border = null)
    } else {
        Chip(container = c.surface, content = c.textPrimary, border = c.border)
    }

    fun topBar(c: KeelColors) = TopBar(container = c.background, content = c.textPrimary, divider = c.border)

    fun sectionHeader(c: KeelColors) =
        SectionHeader(title = c.textPrimary, subtitle = c.textSecondary, accentBar = c.accent)

    fun hero(c: KeelColors) = Hero(
        gradientStart = c.brand,
        gradientEnd = c.brandDeep,
        content = c.onBrand,
        accent = c.accent,
    )
}
