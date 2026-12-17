package dev.keel.extras.drawing

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt

/**
 * The whole drawing as an image [width] pixels wide (3:2), with a transparent background: the eraser erases and the bucket
 * fills the same as on the canvas. To save or share it; it is painted over whatever paper the image
 * is placed on.
 */
fun Sketch.toImage(width: Int): ImageBitmap {
    val height = (width / Sketch.RATIO).roundToInt()
    val image = ImageBitmap(width, height)
    val areas = Bucket.areas(this)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(width.toFloat(), height.toFloat())) {
        drawSketch(this@toImage, areas)
    }
    return image
}
