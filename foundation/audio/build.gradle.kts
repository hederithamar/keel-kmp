plugins {
    alias(libs.plugins.keel.kmp.library)
}

/**
 * The audio the app plays (one track): one at a time, with the screen off and with its controls in the notification
 * (Android) or on the lock screen (iPhone). See [dev.keel.foundation.audio.AudioPlayer].
 */
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
        }
        findByName("androidMain")?.dependencies {
            // ExoPlayer and the media session: notification, lock screen, headphones and watch.
            implementation(libs.androidx.media3.exoplayer)
            implementation(libs.androidx.media3.session)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
