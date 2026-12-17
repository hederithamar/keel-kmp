package dev.keel.foundation.designsystem.component

import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.motion.pressScale
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.Icon
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.sp
import dev.keel.foundation.designsystem.model.Tone
import dev.keel.foundation.designsystem.model.VerticalItemModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

private const val DISABLED_ALPHA = 0.55f

/** Size of the large card: it fits a word like "Administration" on one line. */
/** Wider than tall: the full name fits in up to three lines without being cut off. */
private val CardWidth = 136.dp
private val CardHeight = 104.dp
private val CardPadding = 12.dp
private val CardIcon = 24.dp

/** Width and strength of the fade at the carousel edges (subtle: the last item is still visible). */
private val EdgeFadeWidth = 40.dp
private const val EDGE_FADE_STRENGTH = 0.85f

/**
 * Row of verticals. [compact] = false: large color cards with icon and name (top of the home).
 * [compact] = true: icons with a name, for the fixed version under the header when scrolling.
 */
@Composable
fun KeelVerticalNav(
    items: List<VerticalItemModel>,
    compact: Boolean,
    onClick: (VerticalItemModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    // A new state when the order changes: otherwise the LazyRow stays anchored to the item that was first
    // (e.g. the verticals installed before the server answers) and the real first one ends up hidden on the left.
    val ids = items.map { it.id }
    val listState = remember(ids) { LazyListState() }
    LazyRow(
        state = listState,
        modifier = modifier.edgeFade(listState),
        contentPadding = PaddingValues(horizontal = Spacing.m, vertical = if (compact) Spacing.s else 0.dp),
        horizontalArrangement = Arrangement.spacedBy(if (compact) Spacing.s else Spacing.s + 2.dp),
    ) {
        items(items, key = { it.id }) { item ->
            if (compact) KeelVerticalChip(item, onClick = { onClick(item) }) else KeelVerticalCard(item, onClick = { onClick(item) })
        }
    }
}

/**
 * Large card for a vertical: tone color, icon on top and the full name below (up to three lines).
 * They are the stars of the hub; when scrolling they become the compact row ([KeelVerticalChip]).
 */
@Composable
fun KeelVerticalCard(model: VerticalItemModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val (background, content, iconTint) = verticalColors(model)
    val press = remember { MutableInteractionSource() }
    Column(
        modifier = modifier.pressScale(press)
            .width(CardWidth)
            .height(CardHeight)
            .alpha(if (model.enabled) 1f else DISABLED_ALPHA)
            .clip(RoundedCornerShape(KeelTheme.shapes.large.dp))
            .background(background)
            .clickable(interactionSource = press, indication = LocalIndication.current, onClick = onClick)
            .padding(CardPadding),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        VerticalGlyph(model, size = CardIcon, emojiSize = 24.sp, tint = iconTint)
        Column {
            Text(
                model.fullTitle ?: model.title,
                style = cardTitleStyle(),
                color = content,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            if (!model.enabled) {
                Text(Texts.Common.soon, style = KeelTheme.typography.labelSmall, color = content.copy(alpha = 0.8f))
            }
        }
    }
}

/** Name on the large card: compact so that three lines fit in [CardHeight]. */
@Composable
private fun cardTitleStyle() = KeelTheme.typography.titleSmall.copy(fontSize = 13.sp, lineHeight = 17.sp)

/**
 * Colors of a vertical: its entity's ([VerticalItemModel.background], with white text) or, if it has no
 * identity of its own, the theme tone's.
 */
@Composable
internal fun verticalColors(model: VerticalItemModel): Triple<Color, Color, Color> {
    val colors = KeelTheme.colors
    model.background?.let { return Triple(it.color, Color.White, Color.White) }
    return when (model.tone) {
        Tone.Accent -> Triple(colors.accent.color, colors.onAccent.color, colors.onAccent.color)
        Tone.Campaign -> Triple(colors.campaign.color, colors.onCampaign.color, colors.campaignHighlight.color)
        Tone.Brand -> Triple(colors.brand.color, colors.onBrand.color, colors.brandAccent.color)
        Tone.Soft -> Triple(colors.surfaceSecondary.color, colors.textPrimary.color, colors.actionPrimary.color)
    }
}

/** A vertical in the hub row: its icon in a circle and its name below. It shrinks a little when tapped. */
@Composable
fun KeelVerticalChip(model: VerticalItemModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val press = remember { MutableInteractionSource() }
    Column(
        modifier = modifier.pressScale(press)
            .width(72.dp)
            .clip(RoundedCornerShape(KeelTheme.shapes.medium.dp))
            .clickable(interactionSource = press, indication = LocalIndication.current, onClick = onClick)
            .alpha(if (model.enabled) 1f else DISABLED_ALPHA),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Box(
            modifier = Modifier.size(40.dp).background(colors.surfaceSecondary.color, CircleShape),
            contentAlignment = Alignment.Center,
        ) { VerticalGlyph(model, size = 20.dp, emojiSize = 20.sp) }
        Text(
            model.title,
            style = KeelTheme.typography.labelSmall,
            color = colors.textPrimary.color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun VerticalGlyph(
    model: VerticalItemModel,
    size: Dp,
    emojiSize: TextUnit,
    tint: Color = KeelTheme.colors.actionPrimary.color,
) {
    val icon = KeelIcons.named(model.icon)
    when {
        icon != null -> Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size))
        model.artwork != null -> Text(model.artwork, fontSize = emojiSize)
    }
}

/**
 * Softly fades the carousel edges when there are more items on that side, as a hint that it can be
 * swiped. It is drawn with a mask (DstIn), so it works over any background.
 */
@Composable
private fun Modifier.edgeFade(state: LazyListState, width: Dp = EdgeFadeWidth): Modifier {
    val end by animateFloatAsState(if (state.canScrollForward) EDGE_FADE_STRENGTH else 0f, label = "endFade") // fixed-text: animation name for tooling, never shown
    val start by animateFloatAsState(if (state.canScrollBackward) EDGE_FADE_STRENGTH else 0f, label = "startFade") // fixed-text: animation name for tooling, never shown
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val w = width.toPx().coerceAtMost(size.width / 2)
            if (end > 0f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Black, Color.Black.copy(alpha = 1f - end)),
                        startX = size.width - w,
                        endX = size.width,
                    ),
                    topLeft = Offset(size.width - w, 0f),
                    size = Size(w, size.height),
                    blendMode = BlendMode.DstIn,
                )
            }
            if (start > 0f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Black.copy(alpha = 1f - start), Color.Black),
                        startX = 0f,
                        endX = w,
                    ),
                    size = Size(w, size.height),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
}

/** Height of the vertical row, large (cards) and compact (square with the name below). */
val VerticalRowExpandedHeight = CardHeight
val VerticalRowCollapsedHeight = 64.dp

private val SmallSlot = 72.dp
private val SmallBox = 40.dp

/**
 * The vertical row that collapses: with [progress] 0 they are large cards (color, icon and name inside); with
 * 1, 40dp squares with the name below (the top bar's fixed row). In between, each card shrinks toward its
 * square, the icon gets smaller and the name moves from inside to below. A single row: horizontal scroll is preserved.
 */
@Composable
fun KeelVerticalMorphRow(
    items: List<VerticalItemModel>,
    progress: Float,
    onClick: (VerticalItemModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ids = items.map { it.id }
    val listState = remember(ids) { LazyListState() }
    val t = progress.coerceIn(0f, 1f)
    LazyRow(
        state = listState,
        modifier = modifier.edgeFade(listState),
        contentPadding = PaddingValues(horizontal = Spacing.m),
        horizontalArrangement = Arrangement.spacedBy(lerp(10.dp, Spacing.xs, t)),
    ) {
        items(items, key = { it.id }) { item -> MorphCard(item, t) { onClick(item) } }
    }
}

@Composable
private fun MorphCard(model: VerticalItemModel, t: Float, onClick: () -> Unit) {
    val (background, content, iconTint) = verticalColors(model)
    val textPrimary = KeelTheme.colors.textPrimary.color
    val width = lerp(CardWidth, SmallSlot, t)
    val height = lerp(CardHeight, VerticalRowCollapsedHeight, t)
    // The color square: from the whole card to a square centered at the top.
    val boxWidth = lerp(CardWidth, SmallBox, t)
    val boxHeight = lerp(CardHeight, SmallBox, t)
    val boxX = lerp(0.dp, (SmallSlot - SmallBox) / 2, t)
    val iconSize = lerp(CardIcon, 20.dp, t)
    val press = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier.pressScale(press)
            .width(width)
            .height(height)
            .alpha(if (model.enabled) 1f else DISABLED_ALPHA)
            .clip(RoundedCornerShape(lerp(KeelTheme.shapes.large.dp, KeelTheme.shapes.medium.dp, t)))
            .clickable(interactionSource = press, indication = LocalIndication.current, onClick = onClick),
    ) {
        Box(
            Modifier
                .offset(x = boxX)
                .width(boxWidth)
                .height(boxHeight)
                .clip(RoundedCornerShape(lerp(KeelTheme.shapes.large.dp, KeelTheme.shapes.medium.dp, t)))
                .background(background),
        )
        Box(
            Modifier
                .offset(x = lerp(CardPadding, boxX + (SmallBox - iconSize) / 2, t), y = lerp(CardPadding, (SmallBox - iconSize) / 2, t))
                .size(iconSize),
        ) { VerticalGlyph(model, size = iconSize, emojiSize = 22.sp, tint = iconTint) }
        // Large name, inside the card: it fades out in the first half.
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .width(CardWidth)
                .padding(CardPadding)
                .graphicsLayer { alpha = (1f - t * 2f).coerceIn(0f, 1f) },
        ) {
            // Full name on the card; when collapsed the short one (the initials) stays under the square.
            Text(model.fullTitle ?: model.title, style = cardTitleStyle(), color = content, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (!model.enabled) Text(Texts.Common.soon, style = KeelTheme.typography.labelSmall, color = content.copy(alpha = 0.8f))
        }
        // Small name, below the square: it appears in the second half.
        Text(
            model.title,
            style = KeelTheme.typography.labelSmall,
            color = textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(SmallSlot)
                .graphicsLayer { alpha = (t * 2f - 1f).coerceIn(0f, 1f) },
        )
    }
}
