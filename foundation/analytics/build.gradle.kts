plugins {
    alias(libs.plugins.keel.kmp.library)
}

// Anonymous analytics and crash reporting: Firebase (Analytics and Crashlytics) on Android and iOS, the log elsewhere.
// On iOS the SDK is the Swift one (Swift Package Manager in the Xcode project): the app connects it with installFirebase.
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.foundation.domain)
        }
        findByName("androidMain")?.dependencies {
            implementation(libs.firebase.analytics)
            implementation(libs.firebase.crashlytics)
        }
    }
}
