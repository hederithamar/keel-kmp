// The project's name in the IDE comes from the app's (identity.properties): a derived project does not edit this file.
// Gradle only accepts unaccented letters, numbers, hyphens and underscores: "Tienda Sól" becomes "TiendaSol".
rootProject.name = java.util.Properties().apply { file("identity.properties").reader().use(::load) }
    .getProperty("app.name").orEmpty()
    .let { java.text.Normalizer.normalize(it, java.text.Normalizer.Form.NFD) }
    .replace(Regex("[^A-Za-z0-9_-]"), "").trimStart('-', '_', *"0123456789".toCharArray()).ifEmpty { "App" }
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    resolutionStrategy {
        eachPlugin {
            // The Crashlytics plugin does not publish the "plugin marker" on Google Maven: it is resolved by its artifact.
            if (requested.id.id == "com.google.firebase.crashlytics") {
                useModule("com.google.firebase:firebase-crashlytics-gradle:${requested.version}")
            }
        }
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
    // The libraries a project adds go in its own catalog (`projectLibs.something` in the build.gradle.kts files), not in
    // gradle/libs.versions.toml: that one belongs to the base and changes with every version.
    if (file("gradle/project.versions.toml").exists()) {
        versionCatalogs { create("projectLibs") { from(files("gradle/project.versions.toml")) } }
    }
}

// What the project picks from the base goes in project.properties, a file the base does not have: updating does not clash.
val own = java.util.Properties().apply { file("project.properties").takeIf { it.exists() }?.reader()?.use(::load) }
fun chosen(property: String, key: String) =
    (providers.gradleProperty(property).orNull.orEmpty() + "," + own.getProperty(key).orEmpty()).split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()

// Platforms that can be turned on from gradle.properties.
val androidEnabled = providers.gradleProperty("keel.target.android").orNull?.toBoolean() ?: true
val desktopEnabled = providers.gradleProperty("keel.target.desktop").orNull?.toBoolean() ?: false
val webEnabled = providers.gradleProperty("keel.target.web").orNull?.toBoolean() ?: false

// Modules are discovered by folder, so a project adds its own without touching this file
// (and gets what is new in Keel with no conflicts):
//   apps/shell and apps/<app>-shared, with their entry points apps/<app>-android and apps/<app>-desktop if they exist
//   foundation/<module>: the base's
//   core/<module>: the project's shared modules
//   feature/<name>/api and feature/<name>/impl
//   extras/<module>: optional; only the ones `extras` names in project.properties come in (extras/README.md)
fun File.modules() = listFiles { f -> f.isDirectory && File(f, "build.gradle.kts").exists() }.orEmpty().sortedBy { it.name }

include(":apps:shell")
for (dir in file("apps").modules()) {
    when {
        dir.name.endsWith("-shared") -> include(":apps:${dir.name}")
        dir.name.endsWith("-android") -> if (androidEnabled) include(":apps:${dir.name}")
        dir.name.endsWith("-desktop") -> if (desktopEnabled) include(":apps:${dir.name}")
        dir.name.endsWith("-web") -> if (webEnabled) include(":apps:${dir.name}")
    }
}
for (dir in file("foundation").modules()) include(":foundation:${dir.name}")
// The project's shared modules: what several of its features use (the base ships none, so they never clash).
for (dir in file("core").modules()) include(":core:${dir.name}")
// The optional modules: `keel.extras=drawing,other`, or `all` for every one (this is how the base's verification compiles them).
// A project names them in project.properties (`extras=purchases,revenuecat`); `-Pkeel.extras=` is for testing.
val extras = chosen("keel.extras", "extras")
val available = file("extras").modules()
for (name in extras - "all") {
    require(available.any { it.name == name }) { "The optional modules name \"$name\", which does not exist in extras/ (there are: ${available.joinToString { it.name }})" }
}
for (dir in available) if ("all" in extras || dir.name in extras) include(":extras:${dir.name}")
for (feature in file("feature").listFiles { f -> f.isDirectory }.orEmpty().sortedBy { it.name }) {
    for (dir in feature.modules()) include(":feature:${feature.name}:${dir.name}")
}

// Keel's own detekt rules (tools/detekt-rules): `./gradlew detekt` uses them.
include(":detekt-rules")
project(":detekt-rules").projectDir = file("tools/detekt-rules")
