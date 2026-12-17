package dev.keel.buildlogic

import org.gradle.api.Project
import java.util.Properties

/**
 * The environment the app is compiled against: **test** (`dev`, the test Firebase project) or **production**
 * (`prod`, `keel-app`).
 *
 * How it is decided (the first one that applies):
 * 1. `keel.env=dev|prod` in `-P` or in local.properties.
 * 2. If a release task was requested (`bundleRelease`, `installRelease`…): production.
 * 3. If local.properties has the test keys (`keel.dev.firebase.projectId`): test.
 * 4. Otherwise: production (as before there was a test environment).
 *
 * The release only compiles with production (apps/app-android/build.gradle.kts checks it).
 */
enum class KeelEnvironment(val key: String) {
    DEV("dev"),
    PROD("prod"),
}

/** The root's local.properties (empty if it is not there). With `fileContents` the configuration cache notices if it changes. */
fun Project.localProperties(): Properties = Properties().apply {
    providers.fileContents(rootProject.layout.projectDirectory.file("local.properties")).asText.orNull?.let { load(it.reader()) }
}

/** A value from `-P` or from local.properties, with no environment (empty if it is not there). */
fun Project.rawProperty(key: String): String =
    providers.gradleProperty(key).orNull ?: localProperties().getProperty(key).orEmpty()

fun Project.keelEnvironment(): KeelEnvironment {
    when (rawProperty("keel.env").trim().lowercase()) {
        "dev" -> return KeelEnvironment.DEV
        "prod" -> return KeelEnvironment.PROD
        "" -> Unit
        else -> error("keel.env can only be dev or prod")
    }
    if (gradle.startParameter.taskNames.any { it.contains("release", ignoreCase = true) }) return KeelEnvironment.PROD
    return if (rawProperty("keel.dev.firebase.projectId").isNotBlank()) KeelEnvironment.DEV else KeelEnvironment.PROD
}

/**
 * The keys that change with the environment: in test they are read from `keel.dev.<rest>` (e.g. `keel.dev.firebase.apiKey`),
 * without falling back to the production ones, so as not to mix one project with another's keys.
 */
val ENVIRONMENT_KEYS = setOf(
    "keel.firebase.apiKey", "keel.firebase.projectId", "keel.layouts.baseUrl", "keel.google.webClientId",
    "keel.google.desktopClientId", "keel.google.desktopClientSecret", "keel.firebase.androidAppId",
    "keel.firebase.androidApiKey", "keel.firebase.senderId", "keel.apple.enabled",
)

/** A configuration value for the current environment (see [ENVIRONMENT_KEYS]); the other keys, as they are. */
fun Project.keelPropertyValue(key: String): String =
    if (key in ENVIRONMENT_KEYS && keelEnvironment() == KeelEnvironment.DEV) {
        rawProperty("keel.dev." + key.removePrefix("keel."))
    } else {
        rawProperty(key)
    }
