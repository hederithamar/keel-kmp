package dev.keel.buildlogic

import org.gradle.api.GradleException
import org.gradle.api.Project
import java.util.Properties

/**
 * The project's identity (`identity.properties` at the root): name, id, version, colors, site, contact and time zone. It is the
 * only place where it is stated; the build hands it out (Android, desktop and `AppIdentity` in foundation:common).
 *
 * A project with several apps (`apps/<app>-*`) gives each one what sets it apart in `apps/<app>-shared/app.properties`
 * (`app.name`, `app.id`, `brand.color`, `brand.accent`); what it leaves out comes from `identity.properties`. The
 * version is the same for every app.
 */
class Identity(private val values: Properties, private val file: String = "identity.properties") {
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
    /** Where the privacy policy lives inside [site] (optional; `privacy/` if not said), with a trailing slash. */
    val privacyPath: String
        get() = (values.getProperty("app.privacyPath")?.trim()?.trim('/')?.ifBlank { null } ?: "privacy") + "/"
    /** The site the content comes from, if it is not the app's own (optional; empty if not said). */
    val sourceSite: String get() = values.getProperty("app.sourceSite").orEmpty().trim()
    /** How the app looks until the person chooses (optional): `system` (like the phone, if not said), `light` or `dark`. */
    val theme: String
        get() = (values.getProperty("app.theme")?.trim()?.lowercase()?.ifBlank { null } ?: "system")
            .takeIf { it in setOf("system", "light", "dark") }
            ?: throw GradleException("$file: app.theme is system, light or dark")
    val contactEmail: String get() = required("app.contactEmail")
    val owner: String get() = required("app.owner")
    val ownerAddress: String get() = values.getProperty("app.ownerAddress").orEmpty().trim()
    val utcOffsetHours: Int
        get() = required("app.utcOffsetHours").toIntOrNull()?.takeIf { it in -12..14 }
            ?: throw GradleException("$file: app.utcOffsetHours goes from -12 to 14")

    private fun color(key: String): String = required(key).uppercase().takeIf { Regex("^#[0-9A-F]{6}$").matches(it) }
        ?: throw GradleException("$file: $key must be a color like #1E2128")

    private fun required(key: String): String = values.getProperty(key)?.trim()?.ifBlank { null }
        ?: throw GradleException("$file: $key is missing")

    init {
        if (!Regex("^[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+$").matches(id)) {
            throw GradleException("$file: app.id must be like \"com.company.app\" (lowercase, with a dot)")
        }
    }
}

/** The project's identity. With `fileContents` the configuration cache notices if the file changes. */
fun Project.identity(): Identity {
    val text = providers.fileContents(rootProject.layout.projectDirectory.file("identity.properties")).asText.orNull
        ?: throw GradleException("identity.properties is missing at the project root")
    return Identity(Properties().apply { load(text.reader()) })
}

/** The app a module of `apps/` belongs to (`:apps:shop-android` → `shop`), or null if it is not one of an app's. */
fun Project.appName(): String? =
    Regex("^:apps:(.+)-(shared|android|desktop|web)$").find(path)?.groupValues?.get(1)

/** What `apps/<app>-shared/app.properties` says (empty if the app has no such file, like the base's `app`). */
fun Project.appProperties(app: String? = appName()): Properties = Properties().apply {
    if (app == null) return@apply
    val text = providers.fileContents(rootProject.layout.projectDirectory.file("apps/$app-shared/app.properties")).asText.orNull
    if (text != null) load(text.reader())
}

/**
 * The identity of this module's app: the project's (`identity.properties`) with what `apps/<app>-shared/app.properties`
 * changes. Outside `apps/`, the project's.
 */
fun Project.appIdentity(): Identity {
    val app = appName() ?: return identity()
    val own = appProperties(app)
    if (own.isEmpty) return identity()
    val merged = Properties().apply {
        val base = providers.fileContents(rootProject.layout.projectDirectory.file("identity.properties")).asText.get()
        load(base.reader())
        for (key in listOf("app.name", "app.id", "brand.color", "brand.accent")) own.getProperty(key)?.let { setProperty(key, it) }
    }
    return Identity(merged, "apps/$app-shared/app.properties")
}

