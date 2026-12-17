package dev.keel.foundation.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.dataWithBytes
import platform.Foundation.writeToFile
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController

@Composable
actual fun rememberSharer(): Sharer = remember { IosSharer() }

private class IosSharer : Sharer {
    override fun shareText(text: String, title: String) = present(listOf(text))

    override fun shareImage(png: ByteArray, caption: String, name: String, title: String) {
        val image = UIImage.imageWithData(png.toNSData()) ?: return present(listOf(caption))
        present(listOf(image))
    }

    override fun shareImages(pngs: List<ByteArray>, caption: String, name: String, title: String) {
        val images = pngs.mapNotNull { UIImage.imageWithData(it.toNSData()) }
        if (images.isEmpty()) return present(listOf(caption))
        present(images)
    }

    // A file in the temporary folder: shared as a URL, iOS sends it with its name and type.
    override fun shareFile(bytes: ByteArray, mime: String, fileName: String, caption: String, title: String) {
        val path = NSTemporaryDirectory() + fileName
        if (!bytes.toNSData().writeToFile(path, atomically = true)) return present(listOf(caption))
        present(listOf(NSURL.fileURLWithPath(path)))
    }

    // On iOS it is saved from the share menu ("Save Image"): that way there is no need to ask for Photos access.
    override val canSave: Boolean = false

    override fun saveImage(png: ByteArray, name: String): Boolean = false

    // On iPad the menu appears as a popover and needs somewhere to come from; without that, UIKit crashes the app.
    @OptIn(ExperimentalForeignApi::class)
    private fun present(items: List<Any>) {
        val top = topController() ?: return
        val sheet = UIActivityViewController(items, null)
        sheet.popoverPresentationController?.let { popover ->
            val view = top.view
            popover.sourceView = view
            val center = view.bounds.useContents { CGRectMake(origin.x + size.width / 2, origin.y + size.height / 2, 0.0, 0.0) }
            popover.sourceRect = center
        }
        top.presentViewController(sheet, animated = true, completion = null)
    }

    private fun topController(): UIViewController? {
        var vc = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (vc?.presentedViewController != null) vc = vc.presentedViewController
        return vc
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun ByteArray.toNSData(): NSData =
    if (isEmpty()) NSData() else usePinned { NSData.dataWithBytes(it.addressOf(0), size.toULong()) }

actual fun ImageBitmap.encodePng(): ByteArray =
    Image.makeFromBitmap(asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)?.bytes ?: ByteArray(0)
