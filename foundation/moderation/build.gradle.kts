plugins {
    alias(libs.plugins.keel.kmp.compose)
}

/**
 * Reporting and hiding what people with a role publish: the "⋯" menu on each piece of content with its sheet, and the
 * reports in Firestore, also for whoever handles them. What is hidden is `HiddenContent` (foundation:domain), and each
 * feature filters its own.
 */
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.foundation.common)
            implementation(projects.foundation.data)
            implementation(projects.foundation.domain)
            implementation(projects.foundation.model)
            implementation(projects.foundation.designsystem)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.metrox.viewmodel.compose)
            implementation(libs.ktor.client.core)
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(projects.foundation.testing)
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
        }
    }
}
