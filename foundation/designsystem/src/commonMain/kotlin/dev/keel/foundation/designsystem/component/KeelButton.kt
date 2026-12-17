package dev.keel.foundation.designsystem.component

import dev.keel.foundation.designsystem.motion.pressScale
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.designsystem.token.ComponentTokens

/**
 * DS button. Primary, secondary (outlined) or text, per [ButtonModel.style]. The text one (the soft way out: "Not
 * now", "Better not", "Later") is the same size as the primary: full width, 52 high and the text centered, so that
 * under another button it reads as its partner and is just as easy to tap. In a line of text ("Already have an
 * account? Sign in", "Duplicate") it goes with `fullWidth = false`.
 *
 * [accent] changes the action's color to that of a color family ([ColorFamily]): the primary is filled with it and the
 * secondary takes it for its text and border.
 */
@Composable
fun KeelButton(model: ButtonModel, onClick: () -> Unit, modifier: Modifier = Modifier, accent: ColorFamily? = null) {
    val tokens = ComponentTokens.button(model.style, KeelTheme.colors)
    val primary = model.style == ButtonStyle.Primary
    val container = if (accent != null && primary) accent.action() else tokens.container.color
    val content = when {
        accent == null -> tokens.content.color
        primary -> accent.onAction()
        else -> accent.ink()
    }
    val enabled = model.enabled && !model.loading
    // The indicator finishes its turn before giving the spot back to the text.
    val spinner = rememberSpinner(model.loading)

    if (model.style == ButtonStyle.Text) {
        val press = remember { MutableInteractionSource() }
        TextButton(
            onClick = onClick,
            enabled = enabled,
            interactionSource = press,
            modifier = if (model.fullWidth) modifier.fillMaxWidth().pressScale(press).height(48.dp) else modifier,
            shape = RoundedCornerShape(percent = 50),
            colors = ButtonDefaults.textButtonColors(contentColor = content),
        ) {
            if (spinner.visible) {
                KeelSpinner(spinner, color = content)
            } else {
                Text(model.text, style = KeelTheme.typography.labelLarge)
            }
        }
        return
    }

    // It shrinks a little when pressed (respects the motion level).
    val press = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = press,
        modifier = (if (model.fullWidth) modifier.fillMaxWidth() else modifier).pressScale(press).height(52.dp),
        // Pill, like the chips, the search field and the hero button: a single button shape across the whole app.
        shape = RoundedCornerShape(percent = 50),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            // While loading the filled color is kept; when disabled it is dimmed.
            disabledContainerColor = if (model.loading) container else container.copy(alpha = 0.38f),
            disabledContentColor = if (model.loading) content else content.copy(alpha = 0.6f),
        ),
        border = tokens.border?.let { BorderStroke(1.dp, if (accent != null) accent.ink().copy(alpha = 0.6f) else it.color) },
        elevation = null,
    ) {
        if (spinner.visible) {
            KeelSpinner(spinner, color = content)
        } else {
            Text(model.text, style = KeelTheme.typography.labelLarge)
        }
    }
}

/**
 * A button and its soft way out ("Yes, add it" and "Better not"): one under the other with 4 between them. The text one
 * has no background, so its text is already set apart; with more space it would look like another section.
 */
@Composable
fun KeelButtonStack(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs), content = content)
}
