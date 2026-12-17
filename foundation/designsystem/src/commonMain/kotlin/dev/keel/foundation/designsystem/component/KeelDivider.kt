package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color

/**
 * Design system divider, with the palette's border color. [inset] lets it start further in: 64 below a
 * [KeelListRow] with an icon, so the line starts where the text starts.
 */
@Composable
fun KeelDivider(modifier: Modifier = Modifier, inset: Dp = 0.dp) {
    HorizontalDivider(modifier = modifier.padding(start = inset), thickness = 1.dp, color = KeelTheme.colors.border.color)
}
