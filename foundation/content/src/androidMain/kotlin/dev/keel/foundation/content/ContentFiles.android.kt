package dev.keel.foundation.content

import java.io.File

/**
 * Android: the app's `files/content`, with no permissions or context needed: `java.io.tmpdir` is `context.cacheDir`
 * (`…/<package>/cache`) and `files` sits next to it. Not in the cache: the system clears the cache when space runs
 * low and the app must keep opening with no network.
 */
internal actual fun platformContentDir(): String? {
    val cache = File(System.getProperty("java.io.tmpdir") ?: return null)
    val base = cache.parentFile?.takeIf { cache.name == "cache" } ?: return null
    return File(base, "files/content").apply { mkdirs() }.takeIf { it.isDirectory }?.absolutePath
}

internal actual fun readFile(path: String): String? = File(path).takeIf { it.exists() }?.let { runCatching { it.readText() }.getOrNull() }

internal actual fun writeFile(path: String, text: String) {
    val target = File(path)
    target.parentFile?.mkdirs()
    val tmp = File("$path.tmp")
    tmp.writeText(text)
    if (!tmp.renameTo(target)) {
        target.delete()
        tmp.renameTo(target)
    }
}

internal actual fun deleteFile(path: String) {
    File(path).delete()
}

internal actual val storeKey: String = "android"
