package dev.keel.foundation.designsystem.component

import dev.keel.foundation.designsystem.motion.pressScale
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.model.ArticleCardModel
import dev.keel.foundation.designsystem.model.NoticeStripModel
import androidx.compose.ui.graphics.Color
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/**
 * A notice as a small gradient card for a carousel: in the brand color, who publishes it
 * in gold, the title in white and, if you have not opened it, a dot (red if urgent). It shrinks when tapped.
 */
@Composable
fun KeelNoticeCard(model: NoticeStripModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val press = remember { MutableInteractionSource() }
    val family = ColorFamilies.Slate
    Column(
        modifier.pressScale(press)
            .width(170.dp)
            .clip(RoundedCornerShape(KeelTheme.shapes.large.dp))
            .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(family.deep, family.bright)))
            .clickable(interactionSource = press, indication = LocalIndication.current, enabled = model.action != null, onClick = onClick)
            .padding(Spacing.m - 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (model.unread || model.urgent) Box(Modifier.size(7.dp).clip(RoundedCornerShape(4.dp)).background(if (model.urgent) colors.error.color else colors.brandAccent.color))
            Text(model.eyebrow.uppercase(), style = KeelTheme.text.eyebrow, color = colors.brandAccent.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(model.title, style = KeelTheme.typography.titleSmall, color = colors.onBrand.color, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
