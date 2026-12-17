package dev.keel.foundation.designsystem.component

import dev.keel.foundation.designsystem.layout.ScrollToTopEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.layout.contentWidth
import dev.keel.foundation.designsystem.motion.appearIn
import dev.keel.foundation.designsystem.motion.rememberEntrance
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

private val HeroCorner = 24.dp

/**
 * A screen with a hero (onboarding, Notices, My roles): on top, the brand-blue hero with [top]
 * (the back row or the progress), the gold motif ([motif], one of [HeroMotifs]), [eyebrow], [title] and [detail];
 * [heroExtra] goes at the end of the hero (the search, the figures). Below, over the light background with
 * rounded corners, [content]; [bottom] (the buttons) stays fixed at the bottom and the rest scrolls.
 *
 * It paints the full height: whoever uses it adds no system insets (it adds them itself: the clock at the top and the
 * navigation bar and keyboard at the bottom).
 */
@Composable
fun KeelHeroPage(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    motif: String? = null,
    scroll: ScrollState = rememberScrollState(),
    top: @Composable RowScope.() -> Unit = {},
    heroExtra: @Composable ColumnScope.() -> Unit = {},
    bottom: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = KeelTheme.colors
    val background = colors.background.color
    val brand = Brush.verticalGradient(listOf(colors.brandDeep.color, colors.brand.color))
    val gold = colors.brandAccent.color
    val reveal = rememberEntrance(delayMs = 200L, durationMs = 900)
    LightStatusBarIcons(enabled = true)
    ScrollToTopEffect(scroll)
    Column(modifier.fillMaxSize().background(background).imePadding()) {
        Box(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                Column(
                    Modifier.fillMaxWidth()
                        .drawBehind {
                            drawRect(brand)
                            // The light sheet starts with rounded corners over the blue.
                            val r = HeroCorner.toPx()
                            val sheet = Path().apply {
                                addRoundRect(
                                    RoundRect(0f, size.height - r, size.width, size.height + r, topLeftCornerRadius = CornerRadius(r), topRightCornerRadius = CornerRadius(r)),
                                )
                            }
                            drawPath(sheet, background)
                            drawRect(background, topLeft = Offset(0f, size.height - 1f), size = Size(size.width, 1f))
                        }
                        .heroMotif(motif, gold, sheetInset = HeroCorner + HeroMotifLift, reveal = { reveal })
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .contentWidth()
                        .padding(start = Spacing.l, end = Spacing.l, bottom = HeroCorner + Spacing.l),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, content = top)
                    Spacer(Modifier.height(Spacing.l))
                    Text(eyebrow.uppercase(), style = KeelTheme.text.eyebrow, color = gold, modifier = Modifier.appearIn(0))
                    Text(
                        title,
                        style = KeelTheme.typography.headlineMedium,
                        color = colors.onBrand.color,
                        modifier = Modifier.widthIn(max = 300.dp).semantics { heading() }.appearIn(1),
                    )
                    if (detail != null) {
                        Text(detail, style = KeelTheme.typography.bodyLarge, color = colors.onBrand.color.copy(alpha = 0.78f), modifier = Modifier.appearIn(1))
                    }
                    heroExtra()
                }
                Column(
                    Modifier.fillMaxWidth().contentWidth().padding(horizontal = Spacing.l).padding(bottom = Spacing.l),
                    verticalArrangement = Arrangement.spacedBy(Spacing.m),
                    content = content,
                )
            }
            // When scrolling, what goes up does not overlap the clock and battery: it passes under a strip of blue.
            val covered by animateFloatAsState(if (scroll.value > 0) 1f else 0f)
            Spacer(
                Modifier.fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .graphicsLayer { alpha = covered }
                    .background(colors.brandDeep.color),
            )
        }
        Column(
            Modifier.fillMaxWidth().contentWidth().navigationBarsPadding().padding(horizontal = Spacing.l, vertical = Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            content = bottom,
        )
    }
}

/** The motif stands a little above the sheet. */
private val HeroMotifLift = 12.dp

/**
 * The back control in the hero's top row, as on each platform: on iOS the text with its chevron ("‹ Profile", [label]
 * is "Profile"); on Android and desktop the Material arrow, same as in the top bar ([KeelTopBar]). The arrow
 * says "Back" to screen reader users, like the bar's.
 */
@Composable
fun KeelHeroBack(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = KeelTheme.colors.onBrand.color.copy(alpha = 0.85f)
    if (backIsChevron) {
        androidx.compose.material3.TextButton(onClick = onClick, modifier = modifier) {
            Text("‹ $label", style = KeelTheme.typography.labelLarge, color = color)
        }
    } else {
        androidx.compose.material3.IconButton(onClick = onClick, modifier = modifier) {
            androidx.compose.material3.Icon(dev.keel.foundation.designsystem.model.IconToken.Back.imageVector, contentDescription = Texts.Common.back, tint = color)
        }
    }
}

/**
 * A row of the sheet's cards (Notices, My roles, onboarding): a small 40 cover with the color
 * of its family ([family]) or an icon ([icon], a `KeelIcons` name), [eyebrow], [title], [detail] and, on the right,
 * [trailing] (a switch, an action, the arrow). The whole row is tappable if there is [onClick]. They go in [KeelTypeRowCard], separated
 * with [KeelTileRowDivider].
 */
@Composable
fun KeelTileRow(
    title: String,
    modifier: Modifier = Modifier,
    family: ColorFamily? = null,
    icon: String? = null,
    eyebrow: String? = null,
    detail: String? = null,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val colors = KeelTheme.colors
    Row(
        modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = Spacing.m, vertical = Spacing.s + Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s + Spacing.xs),
    ) {
        when {
            leading != null -> leading()
            family != null -> KeelFamilyArt(family, Modifier.size(TileSize).clip(RoundedCornerShape(11.dp)))
            icon != null -> androidx.compose.foundation.layout.Box(
                Modifier.size(TileSize).clip(RoundedCornerShape(11.dp)).background(colors.surfaceSecondary.color),
                contentAlignment = Alignment.Center,
            ) { KeelIcons.named(icon)?.let { androidx.compose.material3.Icon(it, contentDescription = null, tint = colors.actionPrimary.color, modifier = Modifier.size(20.dp)) } }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            eyebrow?.let { KeelEyebrow(it, color = family?.ink() ?: colors.textAccent.color) }
            Text(title, style = KeelTheme.typography.titleSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = colors.textPrimary.color)
            detail?.let { Text(it, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color) }
        }
        trailing()
    }
}

/** The cover of [KeelTileRow]. */
val TileSize = 40.dp

/** The divider between [KeelTileRow] rows: it starts where the text starts; with [withTile] false, from the edge. */
@Composable
fun KeelTileRowDivider(modifier: Modifier = Modifier, withTile: Boolean = true) {
    androidx.compose.foundation.layout.Box(
        modifier.padding(start = Spacing.m + if (withTile) TileSize + Spacing.s + Spacing.xs else 0.dp).fillMaxWidth().height(1.dp).background(KeelTheme.colors.border.color),
    )
}

/** A figure over the hero (My roles: "2 roles"): the big number and its name, in a glass box. */
@Composable
fun KeelHeroStat(value: String, label: String, modifier: Modifier = Modifier) {
    val onBrand = KeelTheme.colors.onBrand.color
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(onBrand.copy(alpha = 0.1f)).padding(horizontal = Spacing.s + Spacing.xs, vertical = Spacing.s),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(value, style = KeelTheme.typography.titleMedium, color = onBrand)
        Text(label, style = KeelTheme.typography.labelSmall, color = onBrand.copy(alpha = 0.7f))
    }
}

/** The title of a group on the sheet ("I HAVE A CODE", "TIME"): eyebrow in the gold ink. */
@Composable
fun KeelSheetLabel(text: String, modifier: Modifier = Modifier) {
    KeelEyebrow(text, color = KeelTheme.colors.textAccent.color, modifier = modifier.padding(top = Spacing.xs))
}
