package dev.keel.buildlogic

import org.gradle.api.GradleException
import org.gradle.api.Project
import java.util.Properties

/**
 * The project's identity (`identity.properties` at the root): name, id, version, colors, site, contact and time zone. It is the
 * only place where it is stated; the build hands it out (Android, desktop and `AppIdentity` in foundation:common).
 */
class Identity(private val values: Properties) {
    val name: String get() = required("app.name")
    val id: String get() = required("app.id")
    /** The app's version, in SemVer (1.0.0). */
    val version: String
        get() = required("app.version").takeIf { Regex("^\\d+\\.\\d+\\.\\d+$").matches(it) }
            ?: throw GradleException("identity.properties: app.version must be like 1.0.0")
    /** The brand background and what stands out on it, as `#RRGGBB`. */
    val brandColor: String get() = color("brand.color")
    val brandAccent: String get() = color("brand.accent")
    val site: String get() = required("app.site").let { if (it.endsWith("/")) it else "$it/" }
    val contactEmail: String get() = required("app.contactEmail")
    val owner: String get() = required("app.owner")
    val ownerAddress: String get() = values.getProperty("app.ownerAddress").orEmpty().trim()
    val utcOffsetHours: Int
        get() = required("app.utcOffsetHours").toIntOrNull()?.takeIf { it in -12..14 }
            ?: throw GradleException("identity.properties: app.utcOffsetHours goes from -12 to 14")

    private fun color(key: String): String = required(key).uppercase().takeIf { Regex("^#[0-9A-F]{6}$").matches(it) }
        ?: throw GradleException("identity.properties: $key must be a color like #1E2128")

    private fun required(key: String): String = values.getProperty(key)?.trim()?.ifBlank { null }
        ?: throw GradleException("identity.properties: $key is missing")

    init {
        if (!Regex("^[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+$").matches(id)) {
            throw GradleException("identity.properties: app.id must be like \"com.company.app\" (lowercase, with a dot)")
        }
    }
}

/** The project's identity. With `fileContents` the configuration cache notices if the file changes. */
fun Project.identity(): Identity {
    val text = providers.fileContents(rootProject.layout.projectDirectory.file("identity.properties")).asText.orNull
        ?: throw GradleException("identity.properties is missing at the project root")
    return Identity(Properties().apply { load(text.reader()) })
}
