package dev.keel.foundation.designsystem.component

import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.motion.pressScale
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import dev.keel.foundation.designsystem.model.ArticleCardModel

import dev.keel.foundation.designsystem.model.RichBlockKind
import dev.keel.foundation.designsystem.model.RichBlockModel
import dev.keel.foundation.designsystem.model.QuoteModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/*
 * Editorial pieces: what is read (articles, quotes, guides). Literata for content,
 * Inter for labels and dates. No shadows: surface on background.
 */

/** The smallest the text of a quote shrinks to in [KeelArticleCard]. */
private val QUOTE_MIN_SIZE = 11.sp

/** From how many characters on a quote is no longer centered in [KeelArticleCard]. */
private const val LONG_QUOTE = 110

/** Article for a carousel: cropped image (or, without it, the quote with a design from [Designs]), category, title in Literata and date. */
@Composable
fun KeelArticleCard(model: ArticleCardModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val design = if (model.imageUrl == null && model.quote != null) Designs.firstOrNull { it.id == model.design } ?: Designs.first() else null
    val press = remember { MutableInteractionSource() }
    Column(
        modifier = modifier.pressScale(press)
            .width(232.dp)
            // No clipping on the card: only the image is rounded; the text stays free and is not cut off.
            .clickable(interactionSource = press, indication = LocalIndication.current, enabled = model.action != null, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(if (design != null) 168.dp else 144.dp)
                .clip(RoundedCornerShape(KeelTheme.shapes.large.dp))
                .background(colors.surfaceSecondary.color),
        ) {
            if (design != null) {
                // If it fits, at a quote's normal size; a long one shrinks its text until it shows in full.
                val quote = model.quote.orEmpty()
                // Centered, a long quote leaves uneven lines on the card: that one is aligned to the left.
                val shown = if (design.align == TextAlign.Center && quote.length > LONG_QUOTE) design.copy(align = TextAlign.Start) else design
                QuoteArt(quote, shown, KeelTheme.text.quote.fontSize, QUOTE_MIN_SIZE, Modifier.matchParentSize(), quoted = model.quoted)
                // The border separates light designs from the background.
                Box(Modifier.matchParentSize().border(1.dp, colors.border.color, RoundedCornerShape(KeelTheme.shapes.large.dp)))
            }
            model.imageUrl?.let {
                AsyncImage(
                    model = it,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
        model.category?.let {
            Text(
                it.uppercase(),
                style = KeelTheme.text.eyebrow,
                color = colors.textAccent.color,
                modifier = Modifier.padding(top = Spacing.xs),
            )
        }
        Text(
            model.title,
            style = KeelTheme.typography.titleLarge,
            color = colors.textPrimary.color,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        model.meta?.let { Text(it, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color) }
    }
}

/** A quote on a surface: the text in italic Literata and where it comes from below. */
@Composable
fun KeelQuoteCard(model: QuoteModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val press = remember { MutableInteractionSource() }
    Column(
        modifier = modifier.pressScale(press)
            .fillMaxWidth()
            .clip(RoundedCornerShape(KeelTheme.shapes.large.dp))
            .background(colors.surface.color)
            .clickable(interactionSource = press, indication = LocalIndication.current, enabled = model.action != null, onClick = onClick)
            .padding(Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        model.eyebrow?.let { Text(it.uppercase(), style = KeelTheme.text.eyebrow, color = colors.textAccent.color) }
        Text("«${model.text}»", style = KeelTheme.text.quote, color = colors.textPrimary.color)
        if (model.source.isNotBlank()) Text(model.source, style = KeelTheme.typography.labelLarge, color = colors.textSecondary.color)
    }
}

/**
 * A block of long reading, with the side margin [inset] included. Literata for content; the quotes
 * in small chips under their paragraph, so they do not compete with the text.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeelRichBlock(model: RichBlockModel, modifier: Modifier = Modifier, inset: Dp = Spacing.l) {
    val colors = KeelTheme.colors
    val padded = modifier.fillMaxWidth().padding(horizontal = inset)
    when (model.kind) {
        RichBlockKind.Summary -> CitedText(
            model.text,
            style = KeelTheme.text.reading.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary.color,
            modifier = padded
                .padding(vertical = Spacing.s)
                .clip(RoundedCornerShape(KeelTheme.shapes.large.dp))
                .background(colors.surface.color)
                .padding(Spacing.m),
        )
        RichBlockKind.Heading -> Text(
            model.text,
            style = KeelTheme.text.sectionTitle,
            color = colors.textPrimary.color,
            modifier = padded.padding(top = Spacing.l, bottom = Spacing.xs),
        )
        RichBlockKind.Paragraph -> CitedText(
            model.text,
            style = KeelTheme.text.reading,
            color = colors.textPrimary.color,
            modifier = padded.padding(vertical = Spacing.s),
        )
        RichBlockKind.References -> FlowRow(
            modifier = padded.padding(bottom = Spacing.s),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // "¹ Guide, p. 12; ² Manual, ch. 3" → one chip per reference; the one that is recognized opens its sheet.
            val opener = LocalCitationOpener.current
            val linker = LocalReferenceLinker.current
            splitReferences(model.text).forEach { reference ->
                val action = remember(reference, linker) { linker?.actionFor(reference) }
                Text(
                    reference,
                    style = KeelTheme.typography.labelMedium,
                    color = if (action != null && opener != null) colors.textAccent.color else colors.textSecondary.color,
                    modifier = Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .background(colors.surfaceSecondary.color)
                        .then(if (action != null && opener != null) Modifier.clickable(onClickLabel = Texts.Design.read(reference)) { opener(action) } else Modifier)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        RichBlockKind.Quote -> KeelQuoteCard(
            QuoteModel(text = model.text, source = model.reference.orEmpty(), eyebrow = null),
            // A quote with its reference opens its sheet; without a recognized reference it does nothing.
            onClick = run {
                val open = LocalCitationOpener.current
                val linker = LocalReferenceLinker.current
                val action = model.reference?.let { linker?.actionFor(it) }
                if (open != null && action != null) ({ open(action) }) else ({})
            },
            modifier = Modifier.padding(horizontal = inset, vertical = Spacing.s),
        )
        RichBlockKind.List -> Column(padded.padding(vertical = Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            model.items.forEachIndexed { index, item ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Text(
                        if (model.ordered) "${index + 1}." else "•",
                        style = KeelTheme.text.reading,
                        color = colors.textAccent.color,
                        modifier = Modifier.width(28.dp),
                    )
                    CitedText(item, style = KeelTheme.text.reading, color = colors.textPrimary.color, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** Splits "¹ Guide, p. 12; ² Manual, ch. 3" into references, one per `;`. The note number is kept. */
internal fun splitReferences(text: String): List<String> = text.split(";").map { it.trim() }.filter { it.isNotEmpty() }
