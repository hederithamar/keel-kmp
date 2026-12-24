plugins {
    alias(libs.plugins.keel.kmp.compose)
    alias(libs.plugins.kotlin.serialization)
}

/**
 * Server-built screens (dashboards): the hub and each vertical's home are drawn here from a `screenId`, with the
 * sections of foundation:sdui and the components of foundation:designsystem.
 * A feature only contributes its id, its bundled layout (fallback) and, optionally, its actions.
 */
kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.foundation.sdui)
            implementation(projects.foundation.common)
            implementation(projects.foundation.content)
            // Reads config/sections.json when the app opens (SectionAvailabilityInitializer).
            implementation(projects.foundation.startup)
            implementation(projects.foundation.domain)
            implementation(projects.foundation.navigation)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.metrox.viewmodel.compose)
            implementation(libs.androidx.navigation3.ui)
            implementation(libs.ktor.client.core)
            implementation(libs.multiplatform.settings.noarg)
        }
        commonTest.dependencies {
            implementation(projects.foundation.model)
            implementation(libs.ktor.client.mock)
            implementation(libs.multiplatform.settings.test)
        }
        // The bar outside the hub (HubNavHeader), drawn with this computer's graphics engine.
        jvmTest.dependencies {
            implementation(libs.compose.ui.test)
            implementation(compose.desktop.currentOs)
        }
    }
}
