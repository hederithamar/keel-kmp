package dev.keel.foundation.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

@Composable
actual fun rememberSharer(): Sharer = remember { DesktopSharer() }

/** On desktop: text goes to the clipboard and images and files to Downloads. */
private class DesktopSharer : Sharer {
    override fun shareText(text: String, title: String) {
        runCatching { Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null) }
    }

    override fun shareImage(png: ByteArray, caption: String, name: String, title: String) {
        saveImage(png, name)
    }

    override fun shareImages(pngs: List<ByteArray>, caption: String, name: String, title: String) {
        saveImages(pngs, name)
    }

    override fun shareFile(bytes: ByteArray, mime: String, fileName: String, caption: String, title: String) {
        runCatching { File(File(System.getProperty("user.home"), "Downloads").apply { mkdirs() }, fileName).writeBytes(bytes) }
    }

    override val canSave: Boolean = true

    override fun saveImage(png: ByteArray, name: String): Boolean = runCatching {
        val dir = File(System.getProperty("user.home"), "Downloads").apply { mkdirs() }
        File(dir, "$name.png").writeBytes(png)
        true
    }.getOrDefault(false)
}

actual fun ImageBitmap.encodePng(): ByteArray =
    Image.makeFromBitmap(asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)?.bytes ?: ByteArray(0)
