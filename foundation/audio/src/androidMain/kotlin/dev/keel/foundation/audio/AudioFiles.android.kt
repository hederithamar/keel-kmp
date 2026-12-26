package dev.keel.foundation.audio

import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

actual object AudioFiles {
    private val dir: File? get() = AndroidAudio.context?.filesDir?.let { File(it, "audio") }

    actual fun local(id: String): String? = dir?.let { File(it, audioFileName(id)) }?.takeIf { it.isFile }?.absolutePath

    actual suspend fun download(id: String, url: String, session: String?, progress: (Float) -> Unit): Boolean = withContext(Dispatchers.IO) {
        val folder = dir ?: return@withContext false
        folder.mkdirs()
        val target = File(folder, audioFileName(id))
        val part = File(folder, audioFileName(id) + ".part")
        val ok = runCatching {
            val connection = URL(url).openConnection() as HttpURLConnection
            session?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
            try {
                if (connection.responseCode !in 200..299) return@runCatching false
                val total = connection.contentLengthLong
                connection.inputStream.use { input ->
                    part.outputStream().use { output ->
                        val buffer = ByteArray(BUFFER)
                        var done = 0L
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            output.write(buffer, 0, n)
                            done += n
                            if (total > 0) progress((done.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
                part.renameTo(target)
            } finally {
                connection.disconnect()
            }
        }.getOrDefault(false)
        if (!ok) part.delete()
        ok
    }

    actual fun remove(id: String) {
        dir?.let { File(it, audioFileName(id)).delete() }
    }

    actual fun names(): List<String> = dir?.list().orEmpty().filter { it.endsWith(".m4a") }.map { it.removeSuffix(".m4a") }

    private const val BUFFER = 64 * 1024
}
