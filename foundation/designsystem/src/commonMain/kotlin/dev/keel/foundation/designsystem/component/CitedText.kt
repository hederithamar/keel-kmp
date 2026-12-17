package dev.keel.foundation.designsystem.component

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color

/** A reference found inside a text: where it is and the action it opens ("doc/contract-12"). */
data class TextReference(val range: IntRange, val action: String)

/**
 * Recognizes references inside a text to turn them into links: citations from a book, folios, order numbers… Each
 * project supplies its own through [LocalReferenceLinker]; Keel ships none, so without one the text stays plain text.
 */
interface ReferenceLinker {
    /** The references in [text]. [loose]: the text is only references (some notes), so ambiguous ones are accepted. */
    fun find(text: String, loose: Boolean = false): List<TextReference>

    /** The action for a loose reference ("Folio 12"), or `null` if it is not recognized. */
    fun actionFor(reference: String): String?
}

/**
 * The project's reference recognizer. The app shell sets it from the graph: a project contributes one with
 * `@ContributesIntoSet(AppScope::class, binding = binding<ReferenceLinker>())`. There is none by default.
 */
val LocalReferenceLinker = staticCompositionLocalOf<ReferenceLinker?> { null }

/**
 * How a tapped reference inside a text is opened: it receives its action. The app shell sets it with its
 * `openAction`. Without it (tests, a preview), references are not underlined.
 */
val LocalCitationOpener = staticCompositionLocalOf<((String) -> Unit)?> { null }

/**
 * A text with its references underlined and tappable: the project's [ReferenceLinker] finds them. For the screen
 * reader each one is a link. Whatever is not recognized stays as text. [loose]: the text is only references.
 * [quiet]: the reference looks the same as the rest of the text (inside a card, where an underline breaks its style)
 * but still opens when tapped and the screen reader announces it as a link.
 */
@Composable
fun CitedText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    loose: Boolean = false,
    quiet: Boolean = false,
) {
    val opener = LocalCitationOpener.current
    val linker = LocalReferenceLinker.current
    val link = KeelTheme.colors.textAccent.color
    val annotated = remember(text, opener, linker, link, loose, quiet, color) {
        citedString(text, opener, if (quiet) color else link, linker, loose, quiet)
    }
    Text(annotated, style = style, color = color, modifier = modifier)
}

/**
 * [text] with a link on each reference, opened by [opener]; without [opener] or without [linker], the text as is.
 * [quiet]: no underline and in [link], which here is the widget's text color (a link with no style of its own does not
 * inherit the `color` of `Text`: it was drawn dark and on a blue card it could not be seen).
 */
fun citedString(
    text: String,
    opener: ((String) -> Unit)?,
    link: Color,
    linker: ReferenceLinker?,
    loose: Boolean = false,
    quiet: Boolean = false,
): AnnotatedString {
    if (opener == null || linker == null) return AnnotatedString(text)
    val references = linker.find(text, loose)
    if (references.isEmpty()) return AnnotatedString(text)
    val styles = TextLinkStyles(
        if (quiet) SpanStyle(color = link) else SpanStyle(color = link, fontWeight = FontWeight.Medium, textDecoration = TextDecoration.Underline),
    )
    return buildAnnotatedString {
        append(text)
        references.forEach { r ->
            addLink(LinkAnnotation.Clickable(tag = r.action, styles = styles) { opener(r.action) }, r.range.first, r.range.last + 1)
        }
    }
}
