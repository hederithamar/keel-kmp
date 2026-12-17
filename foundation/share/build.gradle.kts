plugins {
    alias(libs.plugins.keel.kmp.compose)
}

/**
 * Sharing images made in the app (a quote, a card): the phone's share menu ([Sharer]), the image formats, the carousel
 * that is recorded exactly as it looks and the row for choosing a design. The features that share use it; none copies
 * it.
 */
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.foundation.designsystem)
            // The app's name, for the album where Android saves the images.
            implementation(projects.foundation.common)
        }
        findByName("androidMain")?.dependencies {
            // FileProvider (androidx.core, comes with activity).
            implementation(libs.androidx.activity.compose)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
