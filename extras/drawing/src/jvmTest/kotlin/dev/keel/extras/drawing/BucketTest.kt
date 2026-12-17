package dev.keel.extras.drawing

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.platform.registerSkikoComposeImplementation
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The paint bucket: fills the closed area where it was tapped and does not spill out. */
class BucketTest {
    /**
     * The bucket paints on an image. Since Compose 1.13 an image outside a window needs the graphics engine
     * registered first; the app does it when it opens its window, a test has to do it itself.
     */
    @OptIn(InternalComposeUiApi::class)
    @BeforeTest
    fun graphics() = registerSkikoComposeImplementation()

    private fun covers(area: FillArea, gx: Int, gy: Int): Boolean {
        val r = area.exact
        var i = 0
        while (i < r.size) {
            if (r[i] == gy && gx >= r[i + 1] && gx < r[i + 2]) return true
            i += 3
        }
        return false
    }

    @Test
    fun fillsInsideARectangleAndNotOutside() {
        val box = Mark(Kind.Rect, 0x1E1446, 1, listOf(200, 200, 600, 600))
        val inside = Mark(Kind.Fill, 0x2F6FDE, 0, listOf(400, 400))
        val outside = Mark(Kind.Fill, 0xE0443E, 0, listOf(900, 100))
        val areas = Bucket.areas(Sketch(listOf(box, inside, outside)))
        assertNull(areas[0])
        val a = areas[1]!!
        assertTrue(a.under)
        assertTrue(covers(a, 200, 200), "the center of the rectangle")
        assertTrue(!covers(a, 50, 50), "outside the rectangle")
        val b = areas[2]!!
        assertTrue(covers(b, 450, 50))
        assertTrue(!covers(b, 200, 200), "the outer one does not get into the rectangle")
        assertEquals(0x2F6FDE, a.color)
    }

    @Test
    fun withoutABucketThereIsNothingToCompute() {
        assertEquals(listOf(null), Bucket.areas(Sketch(listOf(Mark(Kind.Pen, 0, 1, listOf(1, 1))))))
    }

    /** The image to share: 3:2, with the bucket fill inside the rectangle and what is outside transparent. */
    @Test
    fun theImageHasTheWholeDrawing() {
        val box = Mark(Kind.Rect, 0x1E1446, 1, listOf(200, 200, 600, 600))
        val fill = Mark(Kind.Fill, 0x2F6FDE, 0, listOf(400, 400))
        val image = Sketch(listOf(box, fill)).toImage(600)
        assertEquals(400, image.height)
        val pixels = IntArray(600 * 400)
        image.readPixels(pixels)
        assertEquals(0x2F6FDE, pixels[200 * 600 + 200] and 0xFFFFFF, "inside, the bucket color")
        assertEquals(0, pixels[20 * 600 + 20] ushr 24, "outside, transparent")
    }
}
