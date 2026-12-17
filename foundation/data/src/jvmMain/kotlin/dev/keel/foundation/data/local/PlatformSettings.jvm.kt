package dev.keel.foundation.data.local

import dev.keel.foundation.common.AppIdentity
import dev.keel.foundation.common.DesktopData
import com.russhwolf.settings.PropertiesSettings
import com.russhwolf.settings.Settings
import java.io.File
import java.util.Properties

/**
 * Desktop: a `settings.properties` file in the app folder (`DesktopData.dirName`: its id with a leading dot, and `-dev`
 * in the test environment). Each change is written in full to a temporary file and then
 * renamed, so a half-finished shutdown does not leave the file broken.
 */
internal actual fun platformSettings(): Settings {
    val dir = File(System.getProperty("user.home"), DesktopData.dirName).apply { mkdirs() }
    val file = File(dir, "settings.properties")
    val properties = Properties()
    if (file.exists()) runCatching { file.inputStream().use { properties.load(it) } }
    return PropertiesSettings(properties) { props ->
        synchronized(properties) {
            val tmp = File(dir, "settings.properties.tmp")
            tmp.outputStream().use { props.store(it, AppIdentity.NAME) }
            if (!tmp.renameTo(file)) {
                file.delete()
                tmp.renameTo(file)
            }
        }
    }
}
