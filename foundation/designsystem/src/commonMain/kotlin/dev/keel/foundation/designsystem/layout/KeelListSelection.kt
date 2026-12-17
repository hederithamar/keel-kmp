package dev.keel.foundation.designsystem.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/** How strongly the background of the chosen item is painted: a soft gold that lets the text be read. */
private const val SELECTED_FILL = 0.18f

/**
 * What is open in the detail, marked in the list: soft gold background and its
 * border, with the brand's accent ([dev.keel.foundation.designsystem.token.KeelColors.brandAccent]). With nothing chosen it paints nothing, so
 * the row looks the same as on the phone.
 */
@Composable
fun KeelListSelected(
    selected: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(KeelTheme.shapes.medium.dp),
    content: @Composable () -> Unit,
) {
    val accent = KeelTheme.colors.brandAccent.color
    Box(
        modifier.then(
            if (selected) Modifier.clip(shape).background(accent.copy(alpha = SELECTED_FILL)).border(1.dp, accent, shape) else Modifier,
        ),
    ) { content() }
}

/** The detail with nothing open ("Pick someone from the list"): a short text in the center. */
@Composable
fun KeelListDetailEmpty(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(Spacing.xl), contentAlignment = Alignment.Center) {
        Text(
            text,
            style = KeelTheme.typography.bodyMedium,
            color = KeelTheme.colors.textSecondary.color,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp),
        )
    }
}
