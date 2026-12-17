plugins {
    alias(libs.plugins.keel.kmp.compose)
}

/**
 * Reading a QR code with the camera ([QrScanner]): an invitation's or a group's. Android uses the
 * Google Play Services reader (it brings its own screen and does not ask for camera permission); iPhone, a screen with the
 * system camera; on desktop there is none. Features that sign in with a code use it; none of them copies it.
 */
kotlin {
    sourceSets {
        commonMain.dependencies {
            // The app name in the permission text (AppIdentity).
            implementation(projects.foundation.common)
        }
        findByName("androidMain")?.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.play.services.code.scanner)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
