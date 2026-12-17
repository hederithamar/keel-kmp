package dev.keel.foundation.designsystem.component

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color

/**
 * Short line above a title: `eyebrow` style, in uppercase. By default it uses `textAccent`; over a brand
 * background, pass `brandAccent`.
 */
@Composable
fun KeelEyebrow(text: String, modifier: Modifier = Modifier, color: Color = KeelTheme.colors.textAccent.color) {
    Text(text.uppercase(), style = KeelTheme.text.eyebrow, color = color, modifier = modifier)
}
