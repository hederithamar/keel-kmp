package dev.keel.foundation.audio

import kotlin.coroutines.resume
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSURLRequest
import platform.Foundation.NSURLSession
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.dataTaskWithRequest
import platform.Foundation.setValue
import platform.Foundation.writeToFile

@OptIn(ExperimentalForeignApi::class)
actual object AudioFiles {
    private val dir: String?
        get() = (NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).firstOrNull() as? String)?.let { "$it/audio" }

    actual fun local(id: String): String? = dir?.let { "$it/${audioFileName(id)}" }?.takeIf { NSFileManager.defaultManager.fileExistsAtPath(it) }

    actual suspend fun download(id: String, url: String, session: String?, progress: (Float) -> Unit): Boolean = withContext(Dispatchers.IO) {
        val folder = dir ?: return@withContext false
        NSFileManager.defaultManager.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)
        val request = NSMutableURLRequest(uRL = NSURL.URLWithString(url) ?: return@withContext false)
        session?.let { request.setValue("Bearer $it", forHTTPHeaderField = "Authorization") }
        val ok = save(request, "$folder/${audioFileName(id)}")
        if (ok) progress(1f)
        ok
    }

    private suspend fun save(request: NSURLRequest, target: String): Boolean = suspendCancellableCoroutine { waiting ->
        val task = NSURLSession.sharedSession.dataTaskWithRequest(request) { data, response, _ ->
            val found = (response as? NSHTTPURLResponse)?.statusCode in 200L..299L
            waiting.resume(found && data?.writeToFile(target, atomically = true) == true)
        }
        waiting.invokeOnCancellation { task.cancel() }
        task.resume()
    }

    actual fun remove(id: String) {
        local(id)?.let { NSFileManager.defaultManager.removeItemAtPath(it, error = null) }
    }

    actual fun names(): List<String> = dir?.let { NSFileManager.defaultManager.contentsOfDirectoryAtPath(it, error = null) }.orEmpty()
        .filterIsInstance<String>().filter { it.endsWith(".m4a") }.map { it.removeSuffix(".m4a") }
}
