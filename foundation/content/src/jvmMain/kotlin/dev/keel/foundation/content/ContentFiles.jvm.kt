package dev.keel.foundation.content

import dev.keel.foundation.common.DesktopData
import java.io.File

/** Desktop: `~/.keel/content`. */
internal actual fun platformContentDir(): String? =
    File(File(System.getProperty("user.home"), DesktopData.dirName), "content").apply { mkdirs() }.absolutePath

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

internal actual val storeKey: String = "desktop"
