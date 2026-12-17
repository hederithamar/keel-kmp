package dev.keel.foundation.share

import dev.keel.foundation.common.Texts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The pure logic of sharing: the formats, the type size and how several images are saved. */
class ShareFormatTest {
    @Test
    fun eachFormatHasItsAspectRatio() {
        assertEquals(9f / 16f, ShareFormat.Story.ratio)
        assertEquals(1f, ShareFormat.Square.ratio)
        assertEquals(4f / 5f, ShareFormat.Portrait.ratio)
        assertEquals(listOf(Texts.Share.Format.story, Texts.Share.Format.square, Texts.Share.Format.portrait), ShareFormat.entries.map { it.label })
    }

    @Test
    fun longerTextGetsSmallerTypeInEachFormat() {
        val lengths = listOf(10, 70, 71, 130, 131, 200, 201, 300, 301, 1000)
        ShareFormat.entries.forEach { format ->
            val sizes = lengths.map { textScale(it, format) }
            assertEquals(sizes.sortedDescending(), sizes, "in $format")
        }
    }

    @Test
    fun typeSizeBreakpointsFallAtTheirLimits() {
        assertEquals(0.085f, textScale(70, ShareFormat.Portrait))
        assertEquals(0.07f, textScale(71, ShareFormat.Portrait))
        assertEquals(0.07f, textScale(130, ShareFormat.Portrait))
        assertEquals(0.058f, textScale(131, ShareFormat.Portrait))
        assertEquals(0.048f, textScale(300, ShareFormat.Portrait))
        assertEquals(0.04f, textScale(301, ShareFormat.Portrait))
    }

    @Test
    fun inStoryTheTypeIsLargerAndInSquareSmaller() {
        listOf(20, 100, 250, 500).forEach { length ->
            assertTrue(textScale(length, ShareFormat.Story) > textScale(length, ShareFormat.Portrait))
            assertTrue(textScale(length, ShareFormat.Square) < textScale(length, ShareFormat.Portrait))
        }
    }

    @Test
    fun storyIsShownNarrowerSoItFits() {
        assertTrue(previewWidth(ShareFormat.Story) < previewWidth(ShareFormat.Portrait))
        assertTrue(previewWidth(ShareFormat.Portrait) < previewWidth(ShareFormat.Square))
        ShareFormat.entries.forEach { assertTrue(previewWidth(it) in 0f..1f) }
    }

    /** A [Sharer] that only records what it saves; [fails] says which names could not be saved. */
    private class Saving(private val fails: Set<String> = emptySet()) : Sharer {
        val saved = mutableListOf<String>()
        override fun shareText(text: String, title: String) = Unit
        override fun shareImage(png: ByteArray, caption: String, name: String, title: String) = Unit
        override fun shareImages(pngs: List<ByteArray>, caption: String, name: String, title: String) = Unit
        override fun shareFile(bytes: ByteArray, mime: String, fileName: String, caption: String, title: String) = Unit
        override val canSave = true
        override fun saveImage(png: ByteArray, name: String): Boolean {
            saved += name
            return name !in fails
        }
    }

    private val pngs = List(3) { byteArrayOf(it.toByte()) }

    @Test
    fun savingSeveralNumbersThemFromOne() {
        val sharer = Saving()
        assertTrue(sharer.saveImages(pngs, "quote"))
        assertEquals(listOf("quote-1", "quote-2", "quote-3"), sharer.saved)
    }

    @Test
    fun ifOneFailsToSaveTheOthersAreStillTried() {
        val sharer = Saving(fails = setOf("article-2"))
        assertFalse(sharer.saveImages(pngs, "article"))
        assertEquals(listOf("article-1", "article-2", "article-3"), sharer.saved)
    }

    @Test
    fun withoutImagesThereIsNothingToFail() {
        val sharer = Saving()
        assertTrue(sharer.saveImages(emptyList(), "x"))
        assertTrue(sharer.saved.isEmpty())
    }
}
