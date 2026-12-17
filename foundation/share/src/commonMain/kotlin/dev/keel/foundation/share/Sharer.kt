package dev.keel.foundation.share

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

/**
 * Sharing with the phone's menu (WhatsApp, statuses, Instagram, Facebook…) and saving to the gallery. Each platform
 * provides its own: Android (FileProvider and MediaStore), iOS (UIActivityViewController) and desktop (clipboard and
 * Downloads).
 */
interface Sharer {
    /** [title]: the title of Android's share menu ("Share quote"). */
    fun shareText(text: String, title: String)

    /** [name]: the file name, without extension ("quote"). */
    fun shareImage(png: ByteArray, caption: String, name: String, title: String)

    /** Several images together, in order (a carousel); they are named `name-1`, `name-2`… */
    fun shareImages(pngs: List<ByteArray>, caption: String, name: String, title: String)

    /**
     * A file as is (a brochure's PDF), with its type ([mime], "application/pdf") and its name with extension
     * ([fileName], "schedule-november.pdf"), to send by WhatsApp, email…
     */
    fun shareFile(bytes: ByteArray, mime: String, fileName: String, caption: String, title: String)

    /** Whether it can save straight to the gallery; if not, the image is saved from the share menu. */
    val canSave: Boolean

    /** Saves the image; false if it could not be done. */
    fun saveImage(png: ByteArray, name: String): Boolean
}

/** Saves each image as `name-1`, `name-2`…; true only if all were saved. */
fun Sharer.saveImages(pngs: List<ByteArray>, name: String): Boolean =
    pngs.mapIndexed { i, png -> saveImage(png, "$name-${i + 1}") }.all { it }

@Composable
expect fun rememberSharer(): Sharer

/** The captured image, as PNG. */
expect fun ImageBitmap.encodePng(): ByteArray
