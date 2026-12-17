plugins {
    alias(libs.plugins.keel.kmp.compose)
}

/**
 * Optional (extras/README.md). The drawing engine: the drawing as strokes and shapes ([Sketch], its saved format), what
 * is chosen while drawing ([Pad]), the canvas with zoom and the toolbars: vertical (compact), landscape
 * (PRO) and for large screens.
 */
kotlin {
    sourceSets {
        commonMain.dependencies {
            // The texts (Texts).
            implementation(projects.foundation.common)
            implementation(projects.foundation.designsystem)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        // The paint bucket draws into an image (BucketTest): on the JVM, Skia is needed.
        jvmTest.dependencies {
            implementation(compose.desktop.currentOs)
        }
    }
}
