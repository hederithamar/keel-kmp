package dev.keel.extras.drawing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SketchTest {

    @Test
    fun savesAndReadsStrokesShapesAndAnyColor() {
        val sketch = Sketch()
            .plus(Mark(Kind.Pen, 0x123ABC, 3, listOf(0, 0, 500, 799, 1200, 800)))
            .plus(Mark(Kind.Oval, 0xE0443E, 1, listOf(10, 20, 300, 400), filled = true))
            .plus(Mark(Kind.Eraser, 0x000000, 2, listOf(42, 7)))
        val text = sketch.encode()
        assertEquals(sketch, Sketch.decode(text))
        assertEquals(text.length, sketch.textLength)
        // What is not understood (a mark from a newer version, a kind that does not exist) is skipped.
        assertEquals(sketch, Sketch.decode("$text,~z00ffffff0101,~0,9zz,"))
        assertTrue(Sketch.decode(null).blank)
    }

    @Test
    fun olderDrawingsAreReadTheSame() {
        // "7" = color 3 (yellow) × 2 + thick; "0" = thin black.
        val old = Sketch.decode("7" + "10" + "01" + "," + "0" + "0a0b")
        assertEquals(Mark(Kind.Pen, Palette.LEGACY[3], Sketch.THICK, listOf(36, 1)), old.marks[0])
        assertEquals(Mark(Kind.Pen, Palette.LEGACY[0], Sketch.FINE, listOf(10, 11)), old.marks[1])
        // An older version looks for a digit at the start of each mark: "~" is not one and it skips it instead of reading garbage.
        assertNull(Sketch().plus(old.marks[0]).encode().first().digitToIntOrNull(36))
    }

    @Test
    fun doesNotExceedWhatTheRulesAccept() {
        var sketch = Sketch()
        repeat(400) { sketch = sketch.plus(Mark(Kind.Pen, 0, 1, List(40) { 5 })) }
        assertTrue(sketch.encode().length <= Sketch.MAX_TEXT)
        assertEquals(sketch, sketch.plus(Mark(Kind.Pen, 0, 1, List(40) { 5 })))
        assertEquals(sketch, sketch.plus(Mark(Kind.Pen, 0, 1, emptyList())))
    }

    @Test
    fun followsTheFingerWithoutExtraPoints() {
        var points = Sketch.follow(emptyList(), 100, 100)
        points = Sketch.follow(points, 102, 101)
        assertEquals(2, points.size)
        points = Sketch.follow(points, 100, 120)
        assertEquals(4, points.size)
        assertEquals(listOf(0, 800), Sketch.follow(emptyList(), -5, 2000))
        assertEquals(listOf(1200, 0), Sketch.follow(emptyList(), 1500, -3))
    }

    @Test
    fun undoRedoAndWhatIsChosen() {
        var pad = Pad().draw(listOf(1, 1, 50, 50)).draw(listOf(2, 2))
        assertEquals(2, pad.sketch.marks.size)
        pad = pad.undo()
        assertTrue(pad.canRedo)
        pad = pad.redo()
        assertEquals(2, pad.sketch.marks.size)
        assertFalse(pad.canRedo)
        // Drawing something new clears what could be redone.
        pad = pad.undo().draw(listOf(3, 3))
        assertFalse(pad.canRedo)

        // Shapes store only the start and the end; fill only counts for shapes.
        pad = pad.tool(Tool.Rect).fill(true).width(3)
        val rect = pad.mark(listOf(10, 10, 20, 20, 30, 40))
        assertEquals(Mark(Kind.Rect, Palette.BLACK, 3, listOf(10, 10, 30, 40), filled = true), rect)
        assertFalse(pad.tool(Tool.Line).mark(listOf(1, 1, 2, 2))!!.filled)
        assertNull(pad.tool(Tool.Move).mark(listOf(1, 1)))
        assertTrue(pad.thick)
        assertEquals(Sketch.FINE, pad.thick(false).width)

        // A custom color is kept in "The ones you used"; a palette one is not. With the eraser, choosing a color goes back to the pen.
        pad = pad.tool(Tool.Eraser).color(0x7A3E9D).color(Palette.LEGACY[4]).color(0x7A3E9D)
        assertEquals(listOf(0x7A3E9D), pad.recent)
        assertEquals(Tool.Pen, pad.tool)
        assertTrue(pad.fresh().sketch.blank)
        assertEquals(0x7A3E9D, pad.fresh().color)
    }

    /** The bucket: stores only where it was tapped, and a version that does not know it skips it. */
    @Test
    fun theBucketStoresOnePointAndIsReadTheSame() {
        val pad = Pad().tool(Tool.Fill).color(0x2F6FDE).draw(listOf(600, 400, 610, 410))
        val mark = pad.sketch.marks.single()
        assertEquals(Kind.Fill, mark.kind)
        assertEquals(listOf(600, 400), mark.points)
        assertEquals(pad.sketch, Sketch.decode(pad.sketch.encode()))
        assertEquals(0, Sketch.decode("~z00ffffff0a0a").marks.size)
    }
}
