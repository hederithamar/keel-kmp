package dev.keel.foundation.designsystem.component

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.material3.Icon
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.layout.KeelContentWidth
import dev.keel.foundation.designsystem.layout.contentInset
import dev.keel.foundation.designsystem.model.CampaignHeroModel
import dev.keel.foundation.designsystem.model.MediaModel
import dev.keel.foundation.designsystem.model.MediaType
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.text.TextStyle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.em

/**
 * Edge-to-edge campaign hero (also behind the status bar).
 * [scrollProgress] (0..1) is how much the content has covered it: the media blurs and the button
 * fades, all read per frame without recomposing. [bottomInset] leaves free the part covered by the
 * content sheet so the button stays visible.
 *
 * [topInset]: what covers the top (the status bar and the app bar). In the brand hero the text does not rise above it:
 * a long title shrinks its font size until it fits.
 *
 * [onSecondaryBounds]: where the second button ended up (in window coordinates). In the hubs the list sits over the
 * hero and handles touches; with this it knows when the touch was on the button (share) and not on the rest of the hero.
 *
 * [onNaturalHeight]: in the brand hero, the height (px) it needs for its content with no empty space above, or 0 if
 * it no longer fits (it needs its full height); whoever lays it out can adjust to that (the hubs with the segments on top).
 */
@Composable
fun KeelCampaignHero(
    model: CampaignHeroModel,
    onClick: () -> Unit,
    scrollProgress: () -> Float,
    modifier: Modifier = Modifier,
    bottomInset: Dp = 0.dp,
    topInset: Dp = 0.dp,
    onSecondaryClick: () -> Unit = {},
    onSecondaryBounds: (Rect) -> Unit = {},
    onNaturalHeight: (Int) -> Unit = {},
    page: Int = 0,
    pages: Int = 1,
) {
    if (model.media.url == null && model.media.artwork == null) {
        BrandHero(model, onClick, scrollProgress, bottomInset, topInset, onSecondaryClick, onSecondaryBounds, onNaturalHeight, page, pages, modifier)
        return
    }
    Box(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxSize().progressiveBlur(scrollProgress)) {
            KeelMedia(model.media, Modifier.fillMaxSize())
            if (model.title != null || model.subtitle != null) {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = Spacing.l),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    model.title?.let {
                        Text(it, style = KeelTheme.typography.headlineLarge, color = Color.White, textAlign = TextAlign.Center)
                    }
                    model.subtitle?.let {
                        Text(it, style = KeelTheme.typography.titleMedium, color = Color.White, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        model.ctaLabel?.let { label ->
            Surface(
                onClick = onClick,
                shape = RoundedCornerShape(percent = 50),
                color = Color.Black.copy(alpha = 0.35f),
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = bottomInset + Spacing.m)
                    .graphicsLayer { alpha = (1f - scrollProgress() * 2f).coerceIn(0f, 1f) },
            ) {
                Text(
                    label,
                    style = KeelTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
                )
            }
        }
    }
}

/** [CampaignHeroModel.detailsStyle]: the lines as pills in a row (Profile). */
const val DETAILS_CHIPS = "chips"

/** The brand hero title: starts at the headlineMedium size and shrinks by 1 until this one, if it does not fit. */
private val TITLE_MIN_SIZE = 13.sp

/**
 * Text that fits in its space (the hero title, the phrase of [QuoteArt]): measures at each size, from [base] down to
 * [minSize], with the width and height it is given, and keeps the first one where it fits whole and without breaking
 * words. It is measured by hand (not with Compose's autoSize) because on iOS text cut off with "…" counts as fitting
 * and the font never shrank. [behind] draws behind the text with its layout already done.
 */
@Composable
internal fun FittedText(
    text: AnnotatedString,
    base: TextStyle,
    minSize: TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
    behind: (DrawScope.(TextLayoutResult) -> Unit)? = null,
) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier) {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val style = remember(text, width, height, base, minSize) {
            var size = base.fontSize.value
            var chosen: TextStyle
            while (true) {
                chosen = base.copy(fontSize = size.sp, lineHeight = 1.25.em)
                val measured = measurer.measure(text, chosen, constraints = Constraints(maxWidth = width))
                val fits = measured.size.height <= height && measured.multiParagraph.minIntrinsicWidth <= width
                if (height == Constraints.Infinity || fits || size <= minSize.value) break
                size = (size - 1f).coerceAtLeast(minSize.value)
            }
            chosen
        }
        var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
        Text(
            text,
            style = style,
            color = color,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (behind != null) layout = it },
            modifier = if (behind == null) Modifier else Modifier.drawBehind { layout?.let { behind(it) } },
        )
    }
}

/**
 * Hero without media: a plain brand block (brand → ink; in dark, dusk → night) and the text aligned to the
 * left: gold eyebrow, title in Literata, the detail in muted gold, lines ([CampaignHeroModel.details]),
 * figures ([CampaignHeroModel.stats]) and the two buttons (gold and glass). Each cover carries its motif at the bottom
 * right, next to the buttons ([heroMotif]).
 */
@Composable
private fun BrandHero(
    model: CampaignHeroModel,
    onClick: () -> Unit,
    scrollProgress: () -> Float,
    bottomInset: Dp,
    topInset: Dp,
    onSecondaryClick: () -> Unit,
    onSecondaryBounds: (Rect) -> Unit,
    onNaturalHeight: (Int) -> Unit,
    page: Int,
    pages: Int,
    modifier: Modifier = Modifier,
) {
    val colors = KeelTheme.colors
    // The empty space above the text (it stacks from the bottom): the height it needs is the current one minus that
    // gap. All of it is read from the same measurement (the column's height and where its first piece ended up), so it
    // does not chase itself.
    val density = LocalDensity.current
    val paddingPx = with(density) { (topInset + Spacing.s + bottomInset + Spacing.l).roundToPx() }
    val reportNatural by rememberUpdatedState(onNaturalHeight)
    val gradient = heroGradient(model)
    // In a wide window the text lines up with the centered content below.
    val inset = contentInset(KeelContentWidth.Wide)
    // Each cover's motif at the bottom right, next to the buttons; it comes out once on arrival (rememberHeroMotifReveal).
    val reveal = rememberHeroMotifReveal(model.motif)
    Box(
        modifier
            .fillMaxWidth()
            .progressiveBlur(scrollProgress)
            .background(Brush.verticalGradient(gradient))
            // A cover whose family brings its own band artwork carries it instead of the motif ([ColorFamily.hasBand]).
            .then(
                familyOf(model)?.takeIf { it.hasBand && model.motif !in MotifsOverFamily }?.let { family -> Modifier.drawBehind { drawFamilyBand(family, bottomInset, reveal) } }
                    ?: Modifier.heroMotif(model.motif, colors.brandAccent.color, sheetInset = bottomInset, accent = heroToneOf(model.motif)?.accent, reveal = { reveal }),
            ),
    ) {
        // All the height between the top bar and the sheet: the text stacks from the bottom and the title takes the rest.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = Spacing.l + inset, end = Spacing.l + inset, top = topInset + Spacing.s, bottom = bottomInset + Spacing.l)
                .graphicsLayer { alpha = (1f - scrollProgress() * 1.5f).coerceIn(0f, 1f) },
            verticalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.Bottom),
        ) {
            model.eyebrow?.takeIf { it.isNotBlank() }?.let {
                // The eyebrow comes first: whatever is above it is empty space.
                val measureGap = Modifier.onPlaced { spot ->
                    val column = spot.parentLayoutCoordinates ?: return@onPlaced
                    val gap = spot.positionInParent().y.toInt()
                    // With no gap, the text is already tight (the title shrank to fit): it asks for the full height
                    // (0) and is measured again with room; a tight height is never taken as the one that suffices.
                    reportNatural(if (gap > 0 && column.size.height > 0) column.size.height - gap + paddingPx else 0)
                }
                Text(it.uppercase(), style = KeelTheme.text.eyebrow, color = colors.brandAccent.color, modifier = measureGap)
            }
            val avatar = model.avatar?.takeIf { it.isNotBlank() }
            if (avatar != null) {
                // Profile: the initial in a gold circle and, beside it, the name and the email.
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(64.dp).background(colors.brandAccent.color, CircleShape), contentAlignment = Alignment.Center) {
                        Text(avatar.take(1).uppercase(), style = KeelTheme.typography.headlineMedium, color = colors.onBrandAccent.color)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        model.title?.let {
                            Text(it, style = KeelTheme.typography.headlineSmall, color = colors.onBrand.color, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        model.subtitle?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = KeelTheme.typography.bodyMedium, color = colors.onBrand.color.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            } else {
                model.title?.let {
                    // A short title goes big; a long one shrinks its font until it fits in the
                    // height left below the top bar. Only if it does not fit even at the minimum, it is cut with "…".
                    FittedText(AnnotatedString(it), KeelTheme.typography.headlineMedium, TITLE_MIN_SIZE, color = colors.onBrand.color, modifier = Modifier.weight(1f, fill = false))
                }
                model.subtitle?.takeIf { it.isNotBlank() }?.let { HeroDetail(it, heroTextWidth(model.motif), tint = heroToneOf(model.motif)?.accent) }
            }
            KeelHeroStats(model.stats.filter { it.value.isNotBlank() })
            if (model.detailsStyle == DETAILS_CHIPS) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                    model.details.filter { it.text.isNotBlank() }.forEach { line ->
                        Row(
                            Modifier
                                .background(colors.onBrand.color.copy(alpha = 0.14f), RoundedCornerShape(percent = 50))
                                .padding(horizontal = Spacing.s + 2.dp, vertical = Spacing.xs + 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs + 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KeelIcons.named(line.icon)?.let {
                                Icon(it, contentDescription = null, tint = colors.onBrand.color, modifier = Modifier.size(14.dp))
                            }
                            Text(line.text, style = KeelTheme.typography.labelMedium, color = colors.onBrand.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            } else model.details.filter { it.text.isNotBlank() }.forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs + 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    KeelIcons.named(line.icon)?.let {
                        Icon(it, contentDescription = null, tint = colors.brandAccent.color, modifier = Modifier.size(14.dp))
                    }
                    Text(
                        line.text,
                        style = KeelTheme.typography.bodySmall,
                        color = colors.onBrand.color.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                modifier = Modifier.padding(top = Spacing.xs),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s + 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                model.ctaLabel?.let { label -> KeelHeroGoldButton(label, onClick) }
                val secondary = KeelIcons.named(model.secondaryIcon)
                val secondaryLabel = model.secondaryLabel?.takeIf { it.isNotBlank() }
                // The second button is glass (translucent white) and always with text; sharing says "Share".
                val label = secondaryLabel ?: if (secondary != null) Texts.Design.share else null
                if (label != null && !model.secondaryAction.isNullOrBlank()) {
                    KeelHeroGlassButton(label, onSecondaryClick, Modifier.onGloballyPositioned { onSecondaryBounds(it.boundsInWindow()) })
                }
            }
            if (pages > 1) KeelHeroPageDots(page = page, pages = pages, modifier = Modifier.padding(top = Spacing.xs))
        }
    }
}

/**
 * The carousel dots on the home screen: how many covers there are and which one you are on; the current one is a gold
 * pill. They are only seen: whoever cannot see the screen hears "1 of 2" in the hero (`hub.hero.*`).
 */
@Composable
fun KeelHeroPageDots(page: Int, pages: Int, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    Row(modifier.testTag("hub.hero.dots"), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(pages) { i ->
            val current = i == page
            Box(
                Modifier
                    .size(width = if (current) 18.dp else 6.dp, height = 6.dp)
                    .background(if (current) colors.brandAccent.color else colors.onBrand.color.copy(alpha = 0.35f), CircleShape),
            )
        }
    }
}

/** The hero's main button: a gold pill. */
@Composable
fun KeelHeroGoldButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    Surface(onClick = onClick, shape = RoundedCornerShape(percent = 50), color = colors.brandAccent.color, contentColor = colors.onBrandAccent.color, modifier = modifier) {
        // Centered: at full width (onboarding) the text does not stay on the left.
        Text(label, style = KeelTheme.typography.labelLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s + 4.dp))
    }
}

/** The hero's second button: a glass pill (white at 14 %) with white text. */
@Composable
fun KeelHeroGlassButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(onClick = onClick, shape = RoundedCornerShape(percent = 50), color = Color.White.copy(alpha = 0.14f), contentColor = Color.White, modifier = modifier) {
        // Centered: at full width (onboarding) the text does not stay on the left.
        Text(label, style = KeelTheme.typography.labelLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s + 4.dp))
    }
}

/** The hero figures (Profile): little glass boxes with the value and what it is. */
@Composable
fun KeelHeroStats(stats: List<dev.keel.foundation.designsystem.model.HeroStatModel>, modifier: Modifier = Modifier) {
    // A figure with no value (the variable came empty) is not drawn.
    val shown = stats.filter { it.value.isNotBlank() }
    if (shown.isEmpty()) return
    Row(modifier.padding(top = Spacing.xs), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        shown.forEach { stat ->
            Column(
                Modifier
                    .background(KeelTheme.colors.onBrand.color.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                    .padding(horizontal = Spacing.m - 4.dp, vertical = Spacing.s),
            ) {
                Text(stat.value, style = KeelTheme.typography.titleSmall, color = KeelTheme.colors.onBrand.color, maxLines = 1)
                if (stat.label.isNotBlank()) Text(stat.label, style = KeelTheme.typography.labelSmall, color = KeelTheme.colors.onBrand.color.copy(alpha = 0.75f), maxLines = 1)
            }
        }
    }
}

/** A family's band artwork on a carousel cover: at the bottom right over the sheet, next to the buttons. */
private fun DrawScope.drawFamilyBand(family: ColorFamily, sheetInset: Dp, reveal: Float) {
    if (reveal <= 0f) return
    val floor = size.height - sheetInset.toPx()
    clipRect(bottom = floor) { translate(top = floor - BAND_HEIGHT.toPx()) { with(family) { drawBand(reveal) } } }
}

private val BAND_HEIGHT = 170.dp

/** A cover's color family ([CampaignHeroModel.family]), or null if it is the brand's. */
private fun familyOf(model: CampaignHeroModel): ColorFamily? = model.family?.let { ColorFamilies.of(it) }

/**
 * A cover's gradient: the one from its color family ([CampaignHeroModel.family]), the one from its motif's tone
 * ([heroToneOf]) or the brand blue.
 */
@Composable
fun heroGradient(model: CampaignHeroModel?): List<Color> {
    val colors = KeelTheme.colors
    model?.family?.let { ColorFamilies.of(it) }?.let { return listOf(it.deep, it.bright) }
    heroToneOf(model?.motif)?.let { return listOf(it.deep, it.bright) }
    return listOf((model?.media?.placeholder ?: colors.brand).color, colors.brandDeep.color)
}

/**
 * Draws a [MediaModel]. Today: a placeholder color with the art; for gif/video the art moves gently
 * to convey that it is animated media. Next step: image/gif with Coil 3 and video with a
 * player per platform, using media.url, without changing the caller.
 */
@Composable
fun KeelMedia(media: MediaModel, modifier: Modifier = Modifier) {
    val base = (media.placeholder ?: KeelTheme.colors.surfaceSecondary).color
    Box(
        modifier = modifier.background(Brush.verticalGradient(listOf(base, base.copy(alpha = 0.85f), base))),
        contentAlignment = Alignment.Center,
    ) {
        media.artwork?.let { art ->
            if (media.type == MediaType.Image) {
                Text(art, fontSize = 140.sp)
            } else {
                AnimatedArtwork(art)
            }
        }
    }
}

@Composable
private fun BoxScope.AnimatedArtwork(art: String) {
    val transition = rememberInfiniteTransition(label = "media") // fixed-text: animation name for tooling, not shown
    // Read inside graphicsLayer: it animates without recomposing.
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2_400, easing = LinearEasing), RepeatMode.Reverse),
        label = "media-phase", // fixed-text: animation name for tooling, not shown
    )
    Text(
        art,
        fontSize = 140.sp,
        modifier = Modifier.align(Alignment.Center).graphicsLayer {
            val p = phase.value
            val s = 1f + 0.08f * p
            scaleX = s
            scaleY = s
            rotationZ = -8f + 16f * p
        },
    )
}

/**
 * The cover detail (the subtitle) in soft white, not gold: with the label, the button and the drawing there are already
 * three golds and the button must be the first thing seen. With [narrow] (a motif at the height of the text, like the
 * pieces) it stays on its left: narrower and with one more line.
 */
@Composable
private fun HeroDetail(text: String, narrow: Dp?, modifier: Modifier = Modifier, tint: Color? = null) {
    Text(
        text,
        style = KeelTheme.typography.titleSmall,
        // With a tone of its own, the line takes a light shade of its color.
        color = tint?.let { lerp(Color.White, it, 0.4f) } ?: KeelTheme.colors.onBrand.color.copy(alpha = 0.85f),
        maxLines = if (narrow != null) 3 else 2,
        overflow = TextOverflow.Ellipsis,
        modifier = narrow?.let { modifier.widthIn(max = it) } ?: modifier,
    )
}
