plugins {
    alias(libs.plugins.keel.kmp.library)
    alias(libs.plugins.kotlin.serialization)
}

/**
 * Content published in Hosting (screens, directory, configuration) with a single local-storage mechanism and
 * refresh by version manifest. See [dev.keel.foundation.content.HostedContent].
 */
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.foundation.common)
            implementation(projects.foundation.domain)
            implementation(projects.foundation.startup)
            implementation(libs.ktor.client.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.multiplatform.settings.noarg)
        }
        commonTest.dependencies {
            // SessionContentGate, for GatedContentTest: the real one against a fake server.
            implementation(projects.foundation.data)
            implementation(kotlin("test"))
            implementation(libs.ktor.client.mock)
            implementation(libs.multiplatform.settings.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
