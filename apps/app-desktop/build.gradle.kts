import java.util.Properties
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

dependencies {
    implementation(projects.apps.appShared)
    // The window icon (the design system's logo).
    implementation(projects.foundation.designsystem)
    // The window title (AppIdentity).
    implementation(projects.foundation.common)
    implementation(compose.desktop.currentOs)
    // Dispatchers.Main on desktop (viewModelScope uses it).
    implementation(libs.kotlinx.coroutines.swing)

    // The desktop smoke test: the whole app inside a Compose test on JVM, with the fake backend.
    testImplementation(kotlin("test"))
    testImplementation(libs.compose.ui.test)
    testImplementation(projects.foundation.data)
    // The whole app with a fake Firestore (AppUnderTest).
    testImplementation(projects.foundation.testing)
    testImplementation(projects.foundation.network)
}

// The tests read the graph, so they need to see everything it is made of, also what a project adds in `app.modules`: they
// compile against what the app runs with, not only against what app-shared shows.
configurations.testCompileClasspath {
    attributes { attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME)) }
}

tasks.withType<Test>().configureEach {
    // With its own user folder, empty on every run: it starts as a fresh install and does not touch the session
    // or data of this computer's desktop app.
    val smokeHome = layout.buildDirectory.dir("smoke-home").get().asFile
    systemProperty("user.home", smokeHome.absolutePath)
    doFirst { smokeHome.deleteRecursively(); smokeHome.mkdirs() }
    testLogging { showStandardStreams = true }

}

// The project's identity (identity.properties at the root) with what this app changes (apps/<app>-shared/app.properties,
// if another app of the project): this module does not apply a `keel.*` plugin, so it reads them here.
val identity = Properties().apply {
    rootProject.file("identity.properties").inputStream().use { load(it) }
    val app = name.removeSuffix("-desktop")
    rootProject.file("apps/$app-shared/app.properties").takeIf { it.exists() }?.inputStream()?.use { stream ->
        val own = Properties().apply { load(stream) }
        for (key in listOf("app.name", "app.id")) own.getProperty(key)?.let { setProperty(key, it) }
    }
}

// The app version (identity.properties › app.version). macOS does not accept 0.x packages: meanwhile, 1.0.0.
val desktopPackageVersion: String = identity.getProperty("app.version").trim().let { if (it.startsWith("0.")) "1.0.0" else it }

compose.desktop {
    application {
        mainClass = "dev.keel.app.desktop.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = identity.getProperty("app.name")
            packageVersion = desktopPackageVersion
            // Keel logo icon (design system › Logos), with the standard margin of Mac icons.
            macOS {
                iconFile.set(project.file("icons/keel.icns"))
                // Signing and notarization: Compose takes them from ~/.gradle/gradle.properties of the computer that packages
                // (compose.desktop.mac.sign, …signing.identity, …notarization.*), never from the repo.
                bundleID = identity.getProperty("app.id")
            }
            linux { iconFile.set(project.file("icons/keel.png")) }
        }
    }
}
