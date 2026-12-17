package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.model.CardModel
import dev.keel.foundation.designsystem.model.IconToken
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.designsystem.token.ComponentTokens

/** DS card: icon/emoji on the left, title, subtitle and an optional arrow. */
@Composable
fun KeelCard(model: CardModel, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val tokens = ComponentTokens.card(KeelTheme.colors)
    val shape = RoundedCornerShape(KeelTheme.shapes.large.dp)
    val colors = CardDefaults.cardColors(containerColor = tokens.container.color, contentColor = tokens.title.color)
    val border = BorderStroke(1.dp, tokens.border.color)

    val body: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth().padding(Spacing.m),
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            model.leading?.let {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(tokens.leadingContainer.color, RoundedCornerShape(KeelTheme.shapes.medium.dp)),
                    contentAlignment = Alignment.Center,
                ) { Text(it, style = KeelTheme.typography.titleLarge) }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(model.title, style = KeelTheme.typography.titleMedium, color = tokens.title.color)
                model.subtitle?.let {
                    Text(it, style = KeelTheme.typography.bodyMedium, color = tokens.subtitle.color)
                }
            }
            if (model.showChevron) {
                Icon(IconToken.ChevronRight.imageVector, contentDescription = null, tint = tokens.trailingIcon.color)
            }
        }
    }

    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = shape, colors = colors, border = border) {
            body()
        }
    } else {
        Card(modifier = modifier.fillMaxWidth(), shape = shape, colors = colors, border = border) { body() }
    }
}
