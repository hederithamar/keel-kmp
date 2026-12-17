package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.model.SectionHeaderModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.designsystem.token.ComponentTokens

/** Section header: title, accent bar and optional subtitle. */
@Composable
fun KeelSectionHeader(model: SectionHeaderModel, modifier: Modifier = Modifier) {
    val tokens = ComponentTokens.sectionHeader(KeelTheme.colors)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(model.title, style = KeelTheme.typography.headlineMedium, color = tokens.title.color)
        Box(
            Modifier
                .width(40.dp)
                .height(3.dp)
                .background(tokens.accentBar.color, RoundedCornerShape(2.dp)),
        )
        model.subtitle?.let {
            Text(it, style = KeelTheme.typography.bodyLarge, color = tokens.subtitle.color)
        }
    }
}
