import dev.keel.buildlogic.KeelEnvironment
import dev.keel.buildlogic.buildNumber
import dev.keel.buildlogic.appIdentity
import dev.keel.buildlogic.appName
import dev.keel.buildlogic.keelEnvironment
import dev.keel.buildlogic.keelPropertyValue

plugins {
    alias(libs.plugins.keel.android.application)
    alias(libs.plugins.firebase.crashlytics)
    alias(libs.plugins.licensee)
}

// Licenses of what reaches the Android app: they are only listed here; tools/licenses.py checks them.
licensee {
    violationAction(app.cash.licensee.ViolationAction.IGNORE)
}

/** A `-P` or local.properties value, for the environment in use (empty if absent). See build-logic › Environment.kt. */
fun localProperty(key: String): String = keelPropertyValue(key)

/**
 * Like [localProperty], for what each app of the project registers apart in Firebase (its Android app id and key):
 * `<key>.<app>` if this app has its own (keel.firebase.androidAppId.shop), else the project's.
 */
fun appProperty(key: String): String = localProperty("$key.${appName()}").ifBlank { localProperty(key) }

// Test or production. The test one is another app on the phone: another package and another name.
// The name, id and colors: identity.properties (root) and, for another app of the project, apps/<app>-shared/app.properties.
val identity = appIdentity()
val environment = keelEnvironment()
val testEnvironment = environment == KeelEnvironment.DEV

android {
    namespace = "dev.keel.app.android"

    defaultConfig {
        applicationId = identity.id
        if (testEnvironment) applicationIdSuffix = ".dev"
        manifestPlaceholders["appLabel"] = if (testEnvironment) "${identity.name} Test" else identity.name
        // Firebase starts on its own from these resources when the app opens (before the manual initialization of
        // foundation:notifications), as if they came from google-services.json. From local.properties; without the app id it does not start.
        // The brand colors (identity.properties): the icon and startup background, and the logo's.
        resValue("color", "keel_brand", identity.brandColor)
        resValue("color", "keel_splash", identity.brandColor)
        resValue("color", "keel_splash_mark", identity.brandAccent)
        resValue("string", "google_app_id", appProperty("keel.firebase.androidAppId"))
        resValue("string", "google_api_key", appProperty("keel.firebase.androidApiKey"))
        resValue("string", "gcm_defaultSenderId", localProperty("keel.firebase.senderId"))
        resValue("string", "project_id", localProperty("keel.firebase.projectId"))
    }

    buildFeatures {
        resValues = true
    }

    // Store release signing (Android): the upload keystore lives outside the repo; its path and keys, in
    // local.properties. Without them, the release does not build.
    val storeFile = localProperty("keel.release.storeFile")
    if (storeFile.isNotBlank()) {
        signingConfigs {
            create("release") {
                this.storeFile = file(storeFile)
                storePassword = localProperty("keel.release.storePassword")
                keyAlias = localProperty("keel.release.keyAlias")
                keyPassword = localProperty("keel.release.keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8: the app weighs less and is not readable as is. Rules in proguard-rules.pro.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (storeFile.isNotBlank()) signingConfig = signingConfigs.getByName("release")
            // The app does not use google-services.json: the R8 mapping is uploaded by hand with the Firebase CLI
            // to read the Crashlytics failures.
            configure<com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension> { mappingFileUploadEnabled = false }
        }
        // To test R8 on the phone without the store signing: it installs next to the development one (another package;
        // Google login does not work there because the package is not registered).
        create("minified") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".r8"
            matchingFallbacks += "release"
            configure<com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension> { mappingFileUploadEnabled = false }
        }
    }
}

dependencies {
    implementation(projects.apps.appShared)
    // The icons of the bars after the system's startup screen (MainActivity).
    implementation(projects.foundation.designsystem)
    implementation(libs.androidx.activity.compose)
    // Box and semantics in MainActivity: the testTags as ids for end-to-end tests.
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    // System startup with the logo on all Android versions, and exit with a fade.
    implementation(libs.androidx.core.splashscreen)
    // To give notifications the app's context and icon.
    implementation(projects.foundation.notifications)
    implementation(projects.foundation.audio)
    // App Check (monitoring): Play Integrity in release; in debug, the test provider (its token is logged in the
    // console).
    implementation(projects.foundation.network)
    implementation(libs.firebase.appcheck.playintegrity)
    debugImplementation(libs.firebase.appcheck.debug)
}

// A release without the Firebase configuration would go out with the fake backend (and the "demo" track), without
// Crashlytics or push notices: better that it does not build. Nor with network logging on.
val releaseRequired = listOf(
    "keel.firebase.apiKey", "keel.firebase.projectId", "keel.layouts.baseUrl", "keel.google.webClientId",
    "keel.firebase.androidAppId", "keel.firebase.androidApiKey", "keel.firebase.senderId",
    // Without signing, Play does not accept the .aab.
    "keel.release.storeFile", "keel.release.storePassword", "keel.release.keyAlias", "keel.release.keyPassword",
)
val releaseMissing = releaseRequired.filter { appProperty(it).isBlank() }
val releaseLogsNetwork = localProperty("keel.logNetwork") == "true"
// Without git (a zip) or with a shallow clone the build number comes out 1 or very low and Play rejects the upload.
val releaseVersionCode = buildNumber()
// The app id cannot be changed after publishing it: do not let it go out with the base's.
val releaseSampleIdentity = identity.id == "dev.keel.app" && rootProject.file("project.toml").exists()
tasks.matching { it.name.startsWith("pre") && it.name.endsWith("ReleaseBuild") }.configureEach {
    val missing = releaseMissing
    val logs = releaseLogsNetwork
    val code = releaseVersionCode
    val env = environment
    val sample = releaseSampleIdentity
    doFirst {
        if (env != KeelEnvironment.PROD) throw GradleException("Release against the test environment: remove keel.env=dev or use -Pkeel.env=prod")
        if (code <= 1) throw GradleException("Release with versionCode $code: build from a full git clone (git rev-list --count HEAD)")
        if (missing.isNotEmpty()) throw GradleException("Release without configuration in local.properties (Firebase or signing): ${missing.joinToString()}")
        if (logs) throw GradleException("Release with keel.logNetwork=true: remove it from local.properties")
        if (sample) throw GradleException("Release with the base's sample id: set your app's in identity.properties (or apps/<app>-shared/app.properties)")
    }
}

