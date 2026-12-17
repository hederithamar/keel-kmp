package dev.keel.buildlogic

import org.gradle.api.Project

/**
 * The app's version, a single one for Android, iOS, desktop and the one the app knows about itself (`AppVersion`):
 * `app.version` in identity.properties, in SemVer (1.0.0). The project bumps it when cutting a release; it lives with
 * the identity and not in gradle.properties so that bringing in a new version of the base never clashes with it.
 */
fun Project.appVersion(): String = identity().version

/**
 * Build number: the commits of the current branch. It grows on its own with every commit and, since releases come out
 * of `main` (which has everything from `develop`), it never goes down between one published version and the next.
 * Without git (a zip), 1.
 */
fun Project.buildNumber(): Int =
    providers.exec {
        commandLine("git", "rev-list", "--count", "HEAD")
        isIgnoreExitValue = true
    }.standardOutput.asText.get().trim().toIntOrNull() ?: 1
