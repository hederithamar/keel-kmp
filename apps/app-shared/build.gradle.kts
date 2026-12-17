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
// project.properties (`-Pkeel.app.modules=` does the same from the command line, to test combinations).
val ownModules: List<String> = run {
    val own = Properties().apply { rootProject.file("project.properties").takeIf { it.exists() }?.reader()?.use(::load) }
    (providers.gradleProperty("keel.app.modules").orNull.orEmpty() + "," + own.getProperty("app.modules").orEmpty())
        .split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
}

kotlin {
    // Framework consumed by this app's Xcode target.
    targets.withType<KotlinNativeTarget>().configureEach {
        binaries.framework {
            baseName = "KeelApp"
            isStatic = true
        }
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
