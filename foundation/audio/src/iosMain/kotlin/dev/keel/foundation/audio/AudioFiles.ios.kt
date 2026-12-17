package dev.keel.foundation.audio

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.dataWithContentsOfURL
import platform.Foundation.writeToFile

@OptIn(ExperimentalForeignApi::class)
actual object AudioFiles {
    private val dir: String?
        get() = (NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).firstOrNull() as? String)?.let { "$it/audio" }

    actual fun local(id: String): String? = dir?.let { "$it/${audioFileName(id)}" }?.takeIf { NSFileManager.defaultManager.fileExistsAtPath(it) }

    actual suspend fun download(id: String, url: String, progress: (Float) -> Unit): Boolean = withContext(Dispatchers.IO) {
        val folder = dir ?: return@withContext false
        NSFileManager.defaultManager.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)
        val data = NSURL.URLWithString(url)?.let { NSData.dataWithContentsOfURL(it) } ?: return@withContext false
        val ok = data.writeToFile("$folder/${audioFileName(id)}", atomically = true)
        if (ok) progress(1f)
        ok
    }

    actual fun remove(id: String) {
        local(id)?.let { NSFileManager.defaultManager.removeItemAtPath(it, error = null) }
    }
}
