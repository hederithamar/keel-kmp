package dev.keel.foundation.share

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.component.Design
import dev.keel.foundation.designsystem.component.Designs
import dev.keel.foundation.designsystem.component.KeelEyebrow
import dev.keel.foundation.designsystem.component.KeelIcons
import dev.keel.foundation.designsystem.component.QuoteArt
import dev.keel.foundation.designsystem.motion.pressScale
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/**
 * The row of designs: "Random" pinned at the start and each design with its thumbnail ([sample], the real text, small;
 * [quoted] false if it is not a quote and does not carry the design's quotation marks), the selected one with a ring.
 * It scrolls on its own to the selected one when it changes (by swiping the preview or with "Random").
 */
@Composable
fun DesignStrip(
    sample: String,
    selected: Design,
    inset: Dp,
    onPick: (Design) -> Unit,
    onSurprise: () -> Unit,
    modifier: Modifier = Modifier,
    quoted: Boolean = true,
) {
    val colors = KeelTheme.colors
    val index = Designs.indexOf(selected)
    val list = rememberLazyListState(initialFirstVisibleItemIndex = index.coerceAtLeast(0))
    val moves = KeelTheme.motion.moves
    LaunchedEffect(index) {
        // One before the selected one at the start: what is to its left is also visible.
        val target = (index - 1).coerceAtLeast(0)
        if (moves) list.animateScrollToItem(target) else list.scrollToItem(target)
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = inset), verticalAlignment = Alignment.CenterVertically) {
            KeelEyebrow(Texts.Share.design, Modifier.weight(1f))
            Text(Texts.Design.progress(index + 1, Designs.size), style = KeelTheme.typography.labelMedium, color = colors.textSecondary.color)
        }
        // "Random" stays pinned at the start (always at hand); the designs scroll beside it.
        Row(Modifier.fillMaxWidth().padding(start = inset), verticalAlignment = Alignment.CenterVertically) {
            SurpriseTile(onSurprise)
            LazyRow(
                state = list,
                contentPadding = PaddingValues(start = Spacing.s, end = inset),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                modifier = Modifier.weight(1f).testTag("share.designs"),
            ) {
                items(Designs, key = { it.id }) { design ->
                    DesignThumb(sample, design, design == selected, quoted, onClick = { onPick(design) })
                }
            }
        }
    }
}

private val ThumbWidth = 56.dp
private val ThumbHeight = 76.dp

/** "Random": any other design, different from the current one. */
@Composable
private fun SurpriseTile(onClick: () -> Unit) {
    val colors = KeelTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Column(
        Modifier.padding(3.dp).size(ThumbWidth, ThumbHeight).pressScale(interaction).clip(RoundedCornerShape(10.dp))
            .background(colors.surface.color).border(1.dp, colors.border.color, RoundedCornerShape(10.dp))
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .testTag("share.random"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(KeelIcons.Shuffle, contentDescription = null, tint = colors.textPrimary.color, modifier = Modifier.size(20.dp))
        Text(Texts.Share.random, style = KeelTheme.typography.labelSmall, color = colors.textPrimary.color, modifier = Modifier.padding(top = 4.dp))
    }
}

/** A design's thumbnail: the same artwork as the image, with the text in small type; the selected one has a ring. */
@Composable
private fun DesignThumb(sample: String, design: Design, selected: Boolean, quoted: Boolean, onClick: () -> Unit) {
    val colors = KeelTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .border(2.dp, if (selected) colors.brand.color else Color.Transparent, RoundedCornerShape(13.dp))
            .padding(3.dp)
            .size(ThumbWidth, ThumbHeight)
            .pressScale(interaction)
            .clip(RoundedCornerShape(10.dp))
            .selectable(selected = selected, interactionSource = interaction, indication = null, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = Texts.Share.designNumber(Designs.indexOf(design) + 1) }
            .testTag("share.design-${design.id}"),
    ) {
        QuoteArt(text = sample, design = design, maxSize = 7.sp, minSize = 3.sp, modifier = Modifier.fillMaxSize(), quoted = quoted)
    }
}

/** Save or send as text: a tile with icon and name, below the main button. */
@Composable
fun ShareTile(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier.heightIn(min = 52.dp).pressScale(interaction).clip(RoundedCornerShape(16.dp)).background(colors.background.color)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = colors.textPrimary.color, modifier = Modifier.size(20.dp))
        Text(label, style = KeelTheme.typography.labelLarge, color = colors.textPrimary.color, maxLines = 2)
    }
}
