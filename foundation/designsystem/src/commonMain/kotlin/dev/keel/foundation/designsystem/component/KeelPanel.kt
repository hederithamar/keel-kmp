package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/**
 * Design system panel: rounded surface (`large`) with `m` padding and its children in a column with `s` gap.
 * [outlined] swaps the fill for a 1 border in `border`, for a secondary block over the background.
 * [color] replaces the fill (e.g. a brand panel); it does not apply with [outlined].
 */
@Composable
fun KeelPanel(
    modifier: Modifier = Modifier,
    outlined: Boolean = false,
    color: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = KeelTheme.colors
    val shape = RoundedCornerShape(KeelTheme.shapes.large.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (outlined) Modifier.border(BorderStroke(1.dp, colors.border.color), shape)
                else Modifier.background(color ?: colors.surface.color),
            )
            .padding(Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
        content = content,
    )
}
