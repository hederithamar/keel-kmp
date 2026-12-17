plugins {
    alias(libs.plugins.keel.kmp.library)
}

/**
 * Test doubles: a fake Firestore that remembers what is written to it and
 * a session with a fixed person. It is only a `commonTest` dependency: no app ships it.
 */
kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.foundation.data)
            api(projects.foundation.domain)
            api(libs.ktor.client.core)
            api(libs.ktor.client.mock)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            api(libs.kotlinx.serialization.json)
            api(libs.kotlinx.coroutines.test)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
