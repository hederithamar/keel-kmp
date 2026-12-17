import dev.keel.buildlogic.appIdentity
import dev.keel.buildlogic.appProperties
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import java.util.Properties

plugins {
    alias(libs.plugins.keel.kmp.compose)
    alias(libs.plugins.licensee)
}

// The licenses of everything that reaches the app, on each platform. They are only listed here (build/reports/licensee); what
// is allowed is decided by config/licenses.toml and checked by tools/licenses.py.
licensee {
    violationAction(app.cash.licensee.ViolationAction.IGNORE)
}

// The project's modules that go into the app: `app.modules=:feature:orders:api, :feature:orders:impl` in
// project.properties (`-Pkeel.app.modules=` does the same from the command line, to test combinations). Another app of
// the project (apps/<app>-*) says its own in apps/<app>-shared/app.properties; without it, the project's.
val ownModules: List<String> = run {
    val project = Properties().apply { rootProject.file("project.properties").takeIf { it.exists() }?.reader()?.use(::load) }
    val app = appProperties().getProperty("app.modules") ?: project.getProperty("app.modules").orEmpty()
    (providers.gradleProperty("keel.app.modules").orNull.orEmpty() + "," + app)
        .split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
}

// Who this app is (identity.properties and, if it has one, apps/<app>-shared/app.properties): `installThisApp()`, which
// each entry point calls first, so that the name, the id and the colors are this app's (AppIdentity).
abstract class GenerateThisApp : DefaultTask() {
    @get:Input abstract val values: ListProperty<String>
    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val (name, id, color, accent) = values.get().map { "\"" + it.replace("\\", "\\\\").replace("\"", "\\\"") + "\"" }
        outputDir.file("dev/keel/app/ThisApp.kt").get().asFile.apply { parentFile.mkdirs() }.writeText(
            """
            |package dev.keel.app
            |
            |import dev.keel.foundation.common.AppIdentity
            |
            |/** Makes AppIdentity this app's. Generated from identity.properties and apps/<app>-shared/app.properties. */
            |fun installThisApp() = AppIdentity.install(AppIdentity.App($name, $id, $color, $accent))
            |""".trimMargin(),
        )
    }
}

val generateThisApp = tasks.register<GenerateThisApp>("generateThisApp") {
    val identity = appIdentity()
    values.set(listOf(identity.name, identity.id, identity.brandColor, identity.brandAccent))
    outputDir.set(layout.buildDirectory.dir("generated/thisApp"))
}

kotlin {
    // Framework consumed by this app's Xcode target.
    targets.withType<KotlinNativeTarget>().configureEach {
        binaries.framework {
            baseName = "KeelApp"
            isStatic = true
        }
    }

    sourceSets.commonMain {
        kotlin.srcDir(generateThisApp)
    }

    sourceSets.commonMain.dependencies {
        // Login, sign-up, profile, session and foundation.
        implementation(projects.apps.shell)

        // This app's own pieces. What is not here does not enter the graph or the binary.
        implementation(projects.feature.home.api)
        implementation(projects.feature.home.impl)
        implementation(projects.feature.roles.api)
        implementation(projects.feature.roles.impl)
        // Paints the hub and the verticals' homes assembled by the server; on the classpath so Metro sees its ViewModel.
        implementation(projects.foundation.dashboard)
        // Local notifications: on the classpath so Metro sees its binding.
        implementation(projects.foundation.notifications)
        // App Check: iOS installs how to ask for the token (AppCheck.kt).
        implementation(projects.foundation.network)

        // What the project adds (its features and the optional modules it uses): `app.modules` in project.properties.
        // This way a project does not edit this file and receives what is new from the base without conflicts.
        ownModules.forEach { implementation(project(it)) }
    }
}
