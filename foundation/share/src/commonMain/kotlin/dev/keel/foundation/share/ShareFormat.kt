package dev.keel.foundation.share

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.component.Design
import dev.keel.foundation.designsystem.component.DesignMotif
import dev.keel.foundation.designsystem.component.QuoteArt
import dev.keel.foundation.designsystem.component.QuoteArtCaption

/** The image formats: story or status, square post and vertical Facebook/Instagram post. */
enum class ShareFormat(val ratio: Float) {
    Story(9f / 16f),
    Square(1f),
    Portrait(4f / 5f),
    ;

    /** The format's name, in the current language. */
    val label: String
        get() = when (this) {
            Story -> Texts.Share.Format.story
            Square -> Texts.Share.Format.square
            Portrait -> Texts.Share.Format.portrait
        }
}

/**
 * How large the type is, as a fraction of the width: short texts larger; on story (taller) a little more. That way a
 * long text does not overflow and a short one does not get lost.
 */
fun textScale(length: Int, format: ShareFormat): Float {
    val base = when {
        length <= 70 -> 0.085f
        length <= 130 -> 0.07f
        length <= 200 -> 0.058f
        length <= 300 -> 0.048f
        else -> 0.04f
    }
    return when (format) {
        ShareFormat.Story -> base * 1.12f
        ShareFormat.Square -> base * 0.92f
        ShareFormat.Portrait -> base
    }
}

/** How much of the width the preview uses: story (taller) narrower so it fits whole. */
fun previewWidth(format: ShareFormat): Float = when (format) {
    ShareFormat.Story -> 0.62f
    ShareFormat.Portrait -> 0.82f
    ShareFormat.Square -> 0.92f
}

/**
 * A large text image to share ([QuoteArt] with its citation and signature): a phrase, a quote or an article's
 * headline. Plain-color designs start at [textScale]; those with artwork start at a large size. All of them shrink
 * until they fit.
 */
@Composable
fun ShareTextArt(
    text: String,
    citation: String,
    signature: String,
    design: Design,
    format: ShareFormat,
    modifier: Modifier = Modifier,
    quoted: Boolean = true,
) {
    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(format.ratio)) {
        val width = maxWidth.value
        val plain = design.motif == DesignMotif.None && !design.headline
        val size = width * if (plain) textScale(text.length, format) else if (format == ShareFormat.Story) 0.105f else 0.085f
        val caption = (if (plain) size * 0.45f else width * 0.042f).coerceAtLeast(10f).sp
        QuoteArt(
            text = text,
            design = design,
            maxSize = size.sp,
            minSize = (width * 0.04f).sp,
            modifier = Modifier.fillMaxSize(),
            caption = QuoteArtCaption(citation, signature, caption),
            quoted = quoted,
        )
    }
}
