plugins {
    alias(libs.plugins.keel.kmp.compose)
    alias(libs.plugins.kotlin.serialization)
}

/**
 * Server-built screens (dashboards): the hub and each vertical's home are drawn here from a `screenId`, with the
 * sections of core:sdui and the components of core:designsystem.
 * A feature only contributes its id, its bundled layout (fallback) and, optionally, its actions.
 */
kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.sdui)
            implementation(projects.core.common)
            implementation(projects.core.content)
            // Reads config/sections.json when the app opens (SectionAvailabilityInitializer).
            implementation(projects.core.startup)
            implementation(projects.core.domain)
            implementation(projects.core.navigation)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.metrox.viewmodel.compose)
            implementation(libs.androidx.navigation3.ui)
            implementation(libs.ktor.client.core)
            implementation(libs.multiplatform.settings.noarg)
        }
        commonTest.dependencies {
            implementation(projects.core.model)
            implementation(libs.ktor.client.mock)
            implementation(libs.multiplatform.settings.test)
        }
    }
}
