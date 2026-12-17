plugins {
    alias(libs.plugins.keel.kmp.library)
    alias(libs.plugins.kotlin.serialization)
}

/**
 * Content published in Hosting (screens, directory, configuration) with a single local-storage mechanism and
 * refresh by version manifest. See [dev.keel.core.content.HostedContent].
 */
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.common)
            implementation(projects.core.domain)
            implementation(projects.core.startup)
            implementation(libs.ktor.client.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.multiplatform.settings.noarg)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.ktor.client.mock)
            implementation(libs.multiplatform.settings.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
