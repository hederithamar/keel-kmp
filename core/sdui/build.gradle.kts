plugins {
    alias(libs.plugins.keel.kmp.compose)
    alias(libs.plugins.kotlin.serialization)
}

/**
 * Server-driven UI: the versioned schema (home/), the tolerant parser and the renderer (render/)
 * that draws each section with the components of core:designsystem. There is no parallel UI:
 * the server builds the same models the native screens use.
 */
kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.designsystem)
            // attempt { }: like runCatching, without swallowing cancellation.
            implementation(projects.core.common)
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
