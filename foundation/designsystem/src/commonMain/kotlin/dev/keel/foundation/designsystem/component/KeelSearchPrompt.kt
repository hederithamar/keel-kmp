package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.model.SearchPromptModel
import dev.keel.foundation.designsystem.motion.pressScale
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/**
 * The entry to a section that is used by searching, as a banner: brand block
 * in one row with the eyebrow, the question in Literata, the hint ([SearchPromptModel.hint]) and, on the right, its
 * still stamp ([SearchPromptModel.motif], one of [HeroMotifs]). The whole card opens [SearchPromptModel.action], where the actual typing happens.
 */
@Composable
fun KeelSearchPrompt(model: SearchPromptModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val press = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(KeelTheme.shapes.large.dp)
    Row(
        modifier.pressScale(press).fillMaxWidth().clip(shape).background(colors.brand.color)
            .clickable(interactionSource = press, indication = LocalIndication.current, role = Role.Button, onClickLabel = model.title, onClick = onClick)
            .padding(horizontal = Spacing.m, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(model.eyebrow.uppercase(), style = KeelTheme.text.eyebrow, color = colors.brandAccent.color)
            Text(model.title, style = KeelTheme.typography.titleLarge, color = colors.onBrand.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(model.hint, style = KeelTheme.typography.bodySmall, color = colors.onBrand.color.copy(alpha = HINT_ALPHA), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        // The section's stamp in small, instead of a button: the same mark as its cover.
        Box(Modifier.size(width = MotifWidth, height = MotifHeight).heroMotif(model.motif, colors.brandAccent.color, sheetInset = MotifInset))
    }
}

// The motif measures 108 × 56 dp over its "floor" (HeroMotifs): a floor 96 dp below the box keeps it inside, with 4 dp above.
private val MotifWidth = 112.dp
private val MotifHeight = 64.dp
private val MotifInset = (-96).dp
private const val HINT_ALPHA = 0.75f
