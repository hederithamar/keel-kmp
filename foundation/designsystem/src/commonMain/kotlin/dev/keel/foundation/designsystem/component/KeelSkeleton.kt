package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.background
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/** How long a loading block waits before showing, and how long it takes to appear. */
private const val SkeletonDelayMs = 100
private const val SkeletonFadeMs = 300

/**
 * Loading block with a shine that sweeps across the surface. The shine is read in drawBehind:
 * it animates without recomposing. The skeletons below mimic the real size of each section so
 * there are no jumps when the data arrives. It is not shown during the first [SkeletonDelayMs] ms: a load that arrives
 * right away does not flicker.
 */
@Composable
fun KeelSkeleton(modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(KeelTheme.shapes.medium.dp)) {
    // Its screen already showed a skeleton: the content that replaces it does not come in from transparent again.
    dev.keel.foundation.designsystem.motion.MarkSkeletonShown()
    val base = KeelTheme.colors.surfaceSecondary.color
    // The passing shine carries a little of the brand's gold: like light coming through the arcs.
    val highlight = androidx.compose.ui.graphics.lerp(KeelTheme.colors.surface.color, KeelTheme.colors.brandAccent.color, 0.18f).copy(alpha = 0.7f)
    val progress = rememberInfiniteTransition(label = "skeleton").animateFloat( // fixed-text: animation name for tooling, never shown
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_200, easing = LinearEasing)),
        label = "skeleton-shine", // fixed-text: animation name for tooling, never shown
    )
    // No flicker: if what is loading arrives in an instant, the block is hardly seen at all (it keeps its place, transparent);
    // if it takes longer, it comes in with a fade.
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(SkeletonFadeMs, delayMillis = SkeletonDelayMs)) }
    Box(
        modifier.graphicsLayer { alpha = shown.value }.clip(shape).drawBehind {
            val start = -size.width + 2 * size.width * progress.value
            drawRect(
                Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(start, 0f),
                    end = Offset(start + size.width, size.height),
                ),
            )
        },
    )
}

/** While a row of chips loads: four pills the height of a chip. */
@Composable
fun KeelChipRowSkeleton(modifier: Modifier = Modifier) {
    SkeletonRow(spacing = Spacing.s, modifier = modifier) {
        repeat(4) { KeelSkeleton(Modifier.width(120.dp).height(36.dp), RoundedCornerShape(percent = 50)) }
    }
}

/** While a data row loads: its icon and two texts, in a row. */
@Composable
fun KeelInfoRowSkeleton(modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = Spacing.m, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        KeelSkeleton(Modifier.size(24.dp), CircleShape)
        KeelSkeleton(Modifier.width(96.dp).height(14.dp))
        KeelSkeleton(Modifier.width(160.dp).height(14.dp))
    }
}

/** While a carousel with a title loads: the title line and its cards in a row. */
@Composable
fun KeelStoreCarouselSkeleton(modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        KeelSkeleton(Modifier.padding(horizontal = Spacing.m).width(180.dp).height(22.dp))
        SkeletonRow(spacing = Spacing.m) {
            repeat(3) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    KeelSkeleton(Modifier.width(156.dp).height(104.dp), RoundedCornerShape(KeelTheme.shapes.large.dp))
                    KeelSkeleton(Modifier.width(110.dp).height(14.dp))
                    KeelSkeleton(Modifier.width(80.dp).height(12.dp))
                }
            }
        }
    }
}

/** While a carousel of covers loads: two wide cards. */
@Composable
fun KeelBannerCarouselSkeleton(modifier: Modifier = Modifier) {
    SkeletonRow(spacing = Spacing.s, modifier = modifier) {
        repeat(2) { KeelSkeleton(Modifier.width(280.dp).height(148.dp), RoundedCornerShape(KeelTheme.shapes.large.dp)) }
    }
}

/** A row that can extend past the screen (like a carousel) without squashing its children. */
@Composable
private fun SkeletonRow(
    spacing: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState(), enabled = false)
            .padding(horizontal = Spacing.m),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

/** Same shape as a [KeelCard] list (`card_list` section), with or without a title on top. */
@Composable
fun KeelCardListSkeleton(modifier: Modifier = Modifier, count: Int = 4, showHeader: Boolean = false) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        if (showHeader) KeelSkeleton(Modifier.width(160.dp).height(22.dp))
        repeat(count) {
            KeelSkeleton(Modifier.fillMaxWidth().height(64.dp), RoundedCornerShape(KeelTheme.shapes.large.dp))
        }
    }
}

/** Same shape as [KeelShortcutCards] (`shortcut_cards` section): the title and cards two by two. */
@Composable
fun KeelShortcutCardsSkeleton(modifier: Modifier = Modifier, count: Int = 2, showHeader: Boolean = false) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        if (showHeader) KeelSkeleton(Modifier.width(160.dp).height(22.dp))
        repeat((count + 1) / 2) {
            androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                repeat(2) { KeelSkeleton(Modifier.weight(1f).height(104.dp), RoundedCornerShape(KeelTheme.shapes.large.dp)) }
            }
        }
    }
}

/** Same shape as [KeelCampaignBanner] (`campaign_banner` section). */
@Composable
fun KeelCampaignBannerSkeleton(modifier: Modifier = Modifier) {
    KeelSkeleton(
        modifier.padding(horizontal = Spacing.m).fillMaxWidth().height(200.dp),
        RoundedCornerShape(KeelTheme.shapes.large.dp),
    )
}

// ---------- Screen skeletons (the native ones: reading, lists, cards) ----------
// While the information arrives, each screen shows the shape of what it will show, not a "Loading…": that way the
// card that opens it grows into something with a shape and, when the data arrives, the content takes its place without jumps.
// For screen readers they say "Loading" once (not each block).

/** Marks a whole skeleton as "Loading" for screen readers (its blocks say nothing). */
private fun Modifier.loadingSemantics(): Modifier =
    this.semantics(mergeDescendants = true) { contentDescription = Texts.Design.loading }

/** A few lines of text: the last one shorter, like a paragraph. */
@Composable
fun KeelTextLinesSkeleton(modifier: Modifier = Modifier, lines: Int = 3, lineHeight: Dp = 14.dp) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        repeat(lines) { i ->
            KeelSkeleton(Modifier.fillMaxWidth(if (i == lines - 1) 0.6f else 1f).height(lineHeight))
        }
    }
}

/**
 * A reading screen (an article, a notice): the label, the title on two lines, a
 * line of data, a card (the key idea) and paragraphs. [padded]: with the side margin (if the screen does not add it).
 */
@Composable
fun KeelDocumentSkeleton(modifier: Modifier = Modifier, padded: Boolean = true, card: Boolean = true) {
    Column(
        modifier.fillMaxWidth().then(if (padded) Modifier.padding(horizontal = Spacing.m) else Modifier).padding(vertical = Spacing.m).loadingSemantics(),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        KeelSkeleton(Modifier.width(120.dp).height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            KeelSkeleton(Modifier.fillMaxWidth(0.9f).height(26.dp))
            KeelSkeleton(Modifier.fillMaxWidth(0.6f).height(26.dp))
        }
        KeelSkeleton(Modifier.width(180.dp).height(14.dp))
        if (card) KeelSkeleton(Modifier.fillMaxWidth().height(120.dp), RoundedCornerShape(KeelTheme.shapes.large.dp))
        KeelTextLinesSkeleton(lines = 4)
        KeelTextLinesSkeleton(lines = 3)
    }
}

/**
 * A list of rows (notices, branches, roles): [count] rows with their mark on the left
 * ([leading]: a box or a number) and two lines, in a card like the app's lists.
 */
@Composable
fun KeelListSkeleton(modifier: Modifier = Modifier, count: Int = 6, leading: Boolean = true, header: Boolean = false, padded: Boolean = false, announce: Boolean = true) {
    Column(
        modifier.fillMaxWidth().then(if (padded) Modifier.padding(horizontal = Spacing.m) else Modifier).then(if (announce) Modifier.loadingSemantics() else Modifier),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        if (header) KeelSkeleton(Modifier.width(140.dp).height(14.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(KeelTheme.shapes.large.dp)).background(KeelTheme.colors.surface.color)
                .padding(horizontal = Spacing.m, vertical = Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            repeat(count) {
                Row(Modifier.fillMaxWidth().padding(vertical = Spacing.xs), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    if (leading) KeelSkeleton(Modifier.size(36.dp), RoundedCornerShape(KeelTheme.shapes.medium.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        KeelSkeleton(Modifier.fillMaxWidth(0.7f).height(14.dp))
                        KeelSkeleton(Modifier.fillMaxWidth(0.45f).height(12.dp))
                    }
                }
            }
        }
    }
}

/** Something with a cover and parts: the cover (a tall block), the title, a line and the list of its parts. */
@Composable
fun KeelCoverListSkeleton(modifier: Modifier = Modifier, count: Int = 5, padded: Boolean = true) {
    Column(
        modifier.fillMaxWidth().then(if (padded) Modifier.padding(horizontal = Spacing.m) else Modifier).padding(vertical = Spacing.m).loadingSemantics(),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        KeelSkeleton(Modifier.fillMaxWidth().height(168.dp), RoundedCornerShape(KeelTheme.shapes.large.dp))
        KeelSkeleton(Modifier.fillMaxWidth(0.75f).height(24.dp))
        KeelSkeleton(Modifier.width(160.dp).height(14.dp))
        KeelListSkeleton(count = count, announce = false)
    }
}

/** Cards one below another (a catalog, an agenda): [count] cards of [height]. */
@Composable
fun KeelCardsSkeleton(modifier: Modifier = Modifier, count: Int = 3, height: Dp = 112.dp, header: Boolean = true, padded: Boolean = false) {
    Column(
        modifier.fillMaxWidth().then(if (padded) Modifier.padding(horizontal = Spacing.m) else Modifier).loadingSemantics(),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        if (header) KeelSkeleton(Modifier.width(160.dp).height(20.dp))
        repeat(count) { KeelSkeleton(Modifier.fillMaxWidth().height(height), RoundedCornerShape(KeelTheme.shapes.large.dp)) }
    }
}

/** A video (Live, a recording): the 16:9 player and below it its title and data. */
@Composable
fun KeelVideoSkeleton(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().loadingSemantics(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        KeelSkeleton(Modifier.fillMaxWidth().aspectRatio(16f / 9f), RoundedCornerShape(0.dp))
        Column(Modifier.padding(horizontal = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            KeelSkeleton(Modifier.width(110.dp).height(12.dp))
            KeelSkeleton(Modifier.fillMaxWidth(0.8f).height(22.dp))
            KeelSkeleton(Modifier.width(180.dp).height(14.dp))
        }
    }
}
