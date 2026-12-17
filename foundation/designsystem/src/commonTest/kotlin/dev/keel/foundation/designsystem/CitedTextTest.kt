package dev.keel.foundation.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import dev.keel.foundation.designsystem.component.ReferenceLinker
import dev.keel.foundation.designsystem.component.TextReference
import dev.keel.foundation.designsystem.component.citedString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A paragraph's references are links that open their action; with nobody to open or recognize them, plain text. */
class CitedTextTest {
    private val text = "Check Folio 12 before signing; yesterday's folio is already closed."

    /** A test recognizer: "Folio <number>". */
    private val folios = object : ReferenceLinker {
        private val pattern = Regex("Folio (\\d+)")
        override fun find(text: String, loose: Boolean) = pattern.findAll(text).map { TextReference(it.range, "folio/${it.groupValues[1]}") }.toList()
        override fun actionFor(reference: String) = pattern.matchEntire(reference)?.let { "folio/${it.groupValues[1]}" }
    }

    @Test
    fun eachReferenceIsALinkToItsAction() {
        val links = citedString(text, opener = {}, link = Color.Blue, linker = folios).getLinkAnnotations(0, text.length)
        // "yesterday's folio" is not a reference: it carries no number.
        assertEquals(listOf("Folio 12"), links.map { text.substring(it.start, it.end) })
        assertEquals("folio/12", (links.single().item as LinkAnnotation.Clickable).tag)
    }

    @Test
    fun withoutAnOpenerItIsNotUnderlined() {
        assertTrue(citedString(text, opener = null, link = Color.Blue, linker = folios).getLinkAnnotations(0, text.length).isEmpty())
    }

    @Test
    fun withoutARecognizerItStaysAsText() {
        assertTrue(citedString(text, opener = {}, link = Color.Blue, linker = null).getLinkAnnotations(0, text.length).isEmpty())
    }

    @Test
    fun inACardTheReferenceLooksTheSameButOpens() {
        // Inside a card: in the widget's text color (what arrives in `link`), no underline, and it opens.
        val opened = mutableListOf<String>()
        val link = citedString(text, opener = { opened += it }, link = Color.White, linker = folios, quiet = true).getLinkAnnotations(0, text.length).single()
        val clickable = link.item as LinkAnnotation.Clickable
        assertEquals(Color.White, clickable.styles?.style?.color)
        assertEquals(null, clickable.styles?.style?.textDecoration)
        clickable.linkInteractionListener!!.onClick(clickable)
        assertEquals(listOf("folio/12"), opened)
    }
}
