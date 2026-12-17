package dev.keel.extras.drawing

import dev.keel.foundation.common.Texts

/*
 * A drawing in the app. It is saved as strokes and shapes, not as an image: it weighs
 * a few KB and looks sharp on any screen. The canvas is wide (3:2): x goes from 0 to [Sketch.WIDTH] and y from
 * 0 to [Sketch.HEIGHT], regardless of the size of the phone that drew it.
 */

/** What a mark does on the canvas. [code] is what is saved: it is neither changed nor reused. */
enum class Kind(val code: Int) {
    Pen(0),
    Eraser(1),
    Line(2),
    Rect(3),
    Oval(4),
    Triangle(5),

    /** The paint bucket: fills the closed area where it was tapped (a single point). */
    Fill(6),
    ;

    /** Shapes are made from one corner to the other (two points) and can be filled. */
    val shape: Boolean get() = this == Rect || this == Oval || this == Triangle

    /** Those that follow the finger (all their points); the others only store where it started and where it ended. */
    val free: Boolean get() = this == Pen || this == Eraser

    companion object {
        fun of(code: Int): Kind? = entries.firstOrNull { it.code == code }
    }
}

/**
 * A mark: a stroke, a line or a shape. [color] is RGB (`0xRRGGBB`); [width], one of [Sketch.WIDTHS];
 * [points], x, y pairs in canvas units (for shapes and the line, the start and the end; for the bucket, where it was
 * tapped).
 */
data class Mark(val kind: Kind, val color: Int, val width: Int, val points: List<Int>, val filled: Boolean = false) {
    val size: Int get() = points.size / 2

    /** How long it is when saved: the head (`~`, kind, thickness, fill and the color in 6 characters) and 4 characters per point. */
    internal val textLength: Int get() = HEAD + size * 4

    internal companion object {
        const val HEAD = 10
    }
}

/** A drawing: its marks in the order they were made. */
data class Sketch(val marks: List<Mark> = emptyList()) {
    val blank: Boolean get() = marks.isEmpty()

    /** How long it is when saved, without building the text. */
    val textLength: Int get() = marks.sumOf { it.textLength } + (marks.size - 1).coerceAtLeast(0)

    /** With [mark] at the end; if it does not fit in [MAX_TEXT] or has no points, it stays as is. */
    fun plus(mark: Mark): Sketch {
        if (mark.size == 0) return this
        val extra = mark.textLength + if (blank) 0 else 1
        return if (textLength + extra > MAX_TEXT) this else copy(marks = marks + mark)
    }

    /** Without the last mark. */
    fun undo(): Sketch = copy(marks = marks.dropLast(1))

    /**
     * The text that is saved: the marks separated by ",". Each one starts with `~`, its kind ([Kind.code]), its thickness
     * (index into [WIDTHS]) and whether it is filled, one base-36 character each; then its color in 6 hexadecimal characters and
     * its points, two base-36 characters per coordinate.
     *
     * App versions from before the engine do not understand `~` and skip those marks; their drawings (one character for color
     * and thickness, without `~`) are still read here.
     */
    fun encode(): String = marks.joinToString(",") { m ->
        buildString {
            append('~')
            append(m.kind.code.toString(RADIX))
            append(m.width.coerceIn(0, WIDTHS.lastIndex).toString(RADIX))
            append(if (m.filled) '1' else '0')
            append((m.color and 0xFFFFFF).toString(16).padStart(6, '0'))
            m.points.forEachIndexed { i, v -> append(clamp(i, v).toString(RADIX).padStart(2, '0')) }
        }
    }

    companion object {
        /** The canvas width and height in units (3:2). They fit in two base-36 characters (up to 1295). */
        const val WIDTH = 1200
        const val HEIGHT = 800
        const val RATIO = WIDTH.toFloat() / HEIGHT

        /** Coordinate [i] of a list of points (x, y pairs), within the canvas. */
        internal fun clamp(i: Int, v: Int): Int = v.coerceIn(0, if (i % 2 == 0) WIDTH else HEIGHT)

        /** The longest it can be when saved (checked by the Firestore rules: `draw.size() <= 20600`). */
        const val MAX_TEXT = 20_600

        /** The thicknesses, from fine to very thick, in canvas units. "Fine" and "Thick" are 1 and 2. */
        val WIDTHS: List<Int> = listOf(4, 8, 22, 40)
        const val FINE = 1
        const val THICK = 2

        /** How far the finger moves before another point counts: fewer points, the same drawing. */
        const val STEP = 6

        private const val RADIX = 36

        /** Reads what [encode] saved or an older drawing; what is not understood (a mark from a newer version) is skipped. */
        fun decode(text: String?): Sketch = Sketch(text.orEmpty().split(',').mapNotNull { if (it.startsWith('~')) mark(it) else legacy(it) })

        private fun mark(part: String): Mark? {
            if (part.length < Mark.HEAD) return null
            val kind = part[1].digitToIntOrNull(RADIX)?.let(Kind::of) ?: return null
            val width = part[2].digitToIntOrNull(RADIX)?.takeIf { it in WIDTHS.indices } ?: return null
            val color = part.substring(4, Mark.HEAD).toIntOrNull(16) ?: return null
            val points = coords(part.drop(Mark.HEAD)) ?: return null
            return Mark(kind, color, width, points, filled = part[3] == '1')
        }

        /** The older drawings: one character with color (index into [Palette.LEGACY]) × 2 + thick, and the points. */
        private fun legacy(part: String): Mark? {
            val head = part.firstOrNull()?.digitToIntOrNull(RADIX) ?: return null
            val points = coords(part.drop(1)) ?: return null
            val color = Palette.LEGACY.getOrElse(head / 2) { Palette.LEGACY.first() }
            return Mark(Kind.Pen, color, if (head % 2 == 1) THICK else FINE, points)
        }

        private fun coords(body: String): List<Int>? {
            if (body.isEmpty() || body.length % 4 != 0) return null
            return body.chunked(2).mapIndexed { i, it -> clamp(i, it.toIntOrNull(RADIX) ?: return null) }
        }

        /** Adds (x, y) to [points] only if it moved [STEP] away from the last one: the stroke looks the same with far fewer points. */
        fun follow(points: List<Int>, x: Int, y: Int): List<Int> {
            val cx = x.coerceIn(0, WIDTH)
            val cy = y.coerceIn(0, HEIGHT)
            if (points.size >= 2) {
                val dx = cx - points[points.size - 2]
                val dy = cy - points[points.size - 1]
                if (dx * dx + dy * dy < STEP * STEP) return points
            }
            return points + cx + cy
        }
    }
}

/** The 12 quick colors. They are crayons, not interface colors: water looks blue in any theme. */
object Palette {
    /** In the order of the older drawings (their index is what they stored). */
    val LEGACY: List<Int> = listOf(
        0x1E1446, 0xE0443E, 0x2E9E5B, 0xFFC94D, 0x2F6FDE, 0x5EC8F2, 0xFF8A3D, 0x8A5A35, 0xF27AA8, 0x8E5BD6, 0x8E8E9C, 0x9BE564,
    )

    /** So a screen reader says which color it is, in the current language (in the order of [LEGACY]). */
    val NAMES: List<String>
        get() = Texts.Drawing.Colors.run { listOf(black, red, green, yellow, blue, skyBlue, orange, brown, pink, purple, gray, lightGreen) }

    /** How they are arranged: dark and warm on top; greens, blues and pinks below (indices into [LEGACY]). */
    val ROWS: List<List<Int>> = listOf(listOf(0, 10, 7, 1, 6, 3), listOf(11, 2, 5, 4, 9, 8))

    val BLACK: Int = LEGACY[0]
}
