plugins {
    alias(libs.plugins.keel.kmp.compose)
    alias(libs.plugins.kotlin.serialization)
}

/**
 * Optional (extras/README.md). The branch directory (read from Firestore and kept on the phone) and the onboarding step
 * where the person picks theirs. Without a server, two sample branches. How to turn it on: this module's README.md.
 */
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.foundation.common)
            // BranchDesign: a project can draw the step its own way, with its branches and organizations.
            api(projects.foundation.navigation)
            api(projects.foundation.model)
            implementation(projects.foundation.domain)
            implementation(projects.foundation.data)
            implementation(projects.foundation.designsystem)
            implementation(projects.foundation.onboarding)
            implementation(libs.kotlinx.serialization.json)
            // Only to write the page token in the address (encodeURLParameter).
            implementation(libs.ktor.client.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(projects.foundation.testing)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.multiplatform.settings.noarg)
            implementation(libs.multiplatform.settings.test)
            implementation(libs.ktor.client.mock)
        }
        // The step drawn for real (runComposeUiTest), with this computer's graphics engine.
        jvmTest.dependencies {
            implementation(libs.compose.ui.test)
            implementation(compose.desktop.currentOs)
            // Dispatchers.Main on the JVM (collectAsStateWithLifecycle uses it).
            implementation(libs.kotlinx.coroutines.swing)
        }
    }
}
