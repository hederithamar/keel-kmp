package dev.keel.buildlogic

import org.gradle.api.Project

/**
 * Platforms that can be turned on from `gradle.properties` (`keel.target.*`).
 * Every KMP module reads these flags, so adding desktop or web
 * means changing one line and creating the matching entry module.
 */
internal object Platforms {
    fun android(project: Project) = project.flag("keel.target.android", default = true)
    /**
     * iOS only on a Mac: elsewhere (the CI on Linux) it cannot be compiled, so it is not even declared, whatever
     * `keel.target.ios` says. `-Pkeel.target.ios=false` turns it off on a Mac too.
     */
    fun ios(project: Project) = project.flag("keel.target.ios", default = true) &&
        project.providers.systemProperty("os.name").orNull.orEmpty().startsWith("Mac")
    fun desktop(project: Project) = project.flag("keel.target.desktop", default = false)
    /**
     * Web (`wasmJs`) only in the modules of [WEB_MODULES]: turning it on everywhere would require a
     * web version of every per-platform piece (camera, sharing, Firebase…) that nobody uses in the browser.
     */
    fun web(project: Project) = project.flag("keel.target.web", default = false) && project.path in WEB_MODULES

    private val WEB_MODULES = setOf(":foundation:common", ":foundation:model", ":foundation:designsystem", ":extras:database")

    private fun Project.flag(name: String, default: Boolean): Boolean =
        providers.gradleProperty(name).orNull?.toBoolean() ?: default
}
