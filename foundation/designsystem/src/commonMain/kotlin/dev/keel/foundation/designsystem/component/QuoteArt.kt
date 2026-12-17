package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import dev.keel.foundation.designsystem.theme.KeelTheme

/** What accompanies the quote in the shared image (not on the card: its source is below). */
data class QuoteArtCaption(val citation: String, val signature: String, val size: TextUnit)

/**
 * The aspect ratio (width over height) of a quote's card: a compact rectangle that grows a little
 * in height with long quotes, so they fit without tiny text.
 */
fun quoteCardRatio(length: Int): Float = when {
    length <= 100 -> 2.1f
    length <= 150 -> 1.8f
    length <= 200 -> 1.55f
    else -> 1.3f
}

/**
 * A quote with its [design]: the background, the drawing and the text in place, from [maxSize] down to whatever fits (never less
 * than [minSize]). It is the same piece on a card ([caption] null) and in the shared image. With
 * [quoted] false, without the design's «» marks: the text is not a quotation.
 */
@Composable
fun QuoteArt(
    text: String,
    design: Design,
    maxSize: TextUnit,
    minSize: TextUnit,
    modifier: Modifier = Modifier,
    caption: QuoteArtCaption? = null,
    quoted: Boolean = true,
) {
    val measurer = rememberTextMeasurer()
    val quoteStyle = TextStyle(fontFamily = KeelTheme.typography.displayLarge.fontFamily, fontWeight = FontWeight.Bold)
    // Gradients with a drawing run top to bottom (the sky); plain color ones run diagonally.
    val brush = if (design.line) Brush.linearGradient(design.background) else Brush.verticalGradient(design.background)
    BoxWithConstraints(modifier.clipToBounds().background(brush).drawBehind { drawMotif(design.motif, measurer, quoteStyle) }) {
        val card = caption == null
        // On the card, even spacing around (9% of the width): without it, a long text reaches the edges. Those
        // that already reserve space above or below for their drawing (mountains, waves) keep less so the longest fits.
        val cardSide = when {
            design.motif == DesignMotif.Frame -> 0.1f
            design.cardTop > 0f || design.cardBottom > 0f -> 0.07f
            else -> 0.09f
        }
        val side = maxWidth * if (card) cardSide else design.side
        val start = design.start?.let { maxWidth * (if (card) it else it + 0.03f) } ?: side
        val signatureSpace = if (card) 0.dp else maxHeight * (design.signatureBottom + 0.02f) + 14.dp
        val top = maxHeight * (if (card) design.cardTop else design.top) + side * if (card) (if (design.cardTop > 0f) 0.4f else 0.85f) else if (design.top > 0f) 0.4f else 1.2f
        val bottom = max(maxHeight * (if (card) design.cardBottom else design.bottom), if (card) side * 0.85f else signatureSpace)
        val horizontal = when (design.align) {
            TextAlign.Center -> Alignment.CenterHorizontally
            TextAlign.End -> Alignment.End
            else -> Alignment.Start
        }
        Column(
            Modifier.fillMaxSize().padding(start = start, end = side, top = top, bottom = bottom),
            horizontalAlignment = horizontal,
            verticalArrangement = Arrangement.spacedBy(0.dp, design.vertical),
        ) {
            if (caption != null && design.line) {
                Spacer(Modifier.width(this@BoxWithConstraints.maxWidth * 0.12f).height(2.dp).background(design.accent))
                Spacer(Modifier.height(side * 0.5f))
            }
            FittedText(
                design.layoutText(text, quoted),
                design.textStyle(maxSize),
                minSize,
                design.text,
                Modifier.weight(1f, fill = false),
                behind = if (design.motif == DesignMotif.Notebook) DrawScope::notebookLines else null,
            )
            caption?.let {
                Spacer(Modifier.height(side * 0.5f))
                Text(it.citation, style = captionStyle(it.size, design.accent, design.align).copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp))
            }
        }
        caption?.let {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = start, end = side, bottom = maxHeight * design.signatureBottom)) {
                Text(
                    it.signature,
                    style = captionStyle(it.size * 0.8f, design.signature.copy(alpha = 0.75f), design.align).copy(letterSpacing = 1.sp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun captionStyle(size: TextUnit, color: Color, align: TextAlign) =
    TextStyle(fontFamily = KeelTheme.typography.bodyLarge.fontFamily, fontSize = size, color = color, textAlign = align)

/** The text with its «» marks (if it is a quotation) and, in a headline, the first sentence large and the rest at three quarters. */
internal fun Design.layoutText(phrase: String, cited: Boolean = true): AnnotatedString {
    val text = if (quoted && cited) "«$phrase»" else phrase
    val cut = if (headline) headlineEnd(text) else 0
    if (cut == 0) return AnnotatedString(text)
    return buildAnnotatedString {
        withStyle(ParagraphStyle(lineHeight = 1.25.em)) { append(text.take(cut)) }
        withStyle(ParagraphStyle(lineHeight = 0.96.em)) {
            withStyle(SpanStyle(fontSize = 0.74.em, fontWeight = FontWeight.Normal)) { append(text.drop(cut)) }
        }
    }
}

/** Where the first sentence ends (through its punctuation mark and the space); 0 if there is no break with some text on each side. */
internal fun headlineEnd(text: String): Int {
    val mark = (12 until text.length - 1).firstOrNull { text[it] in ",;:." && text[it + 1] == ' ' } ?: return 0
    return mark + 2
}

/** The notebook lines, in rhythm with the text; they continue outside the text up to the edge (the canvas clips them). */
private fun DrawScope.notebookLines(layout: TextLayoutResult) {
    val step = if (layout.lineCount > 1) layout.getLineBaseline(1) - layout.getLineBaseline(0) else layout.size.height.toFloat()
    val first = layout.firstBaseline + step * 0.12f
    val far = size.width * 4
    for (k in -40..60) drawLine(Color(0xFFD3E0EC), Offset(-far, first + k * step), Offset(far, first + k * step), 1.dp.toPx())
}
