plugins {
    alias(libs.plugins.keel.kmp.compose)
    alias(libs.plugins.kotlin.serialization)
}

/**
 * The contract of an onboarding step: each feature contributes its own (see OnboardingStep). Also the welcome
 * walkthrough and the what's-new items (`tips/`): their catalog in Hosting, what has been seen on the phone and which one is due.
 */
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.foundation.common)
            implementation(projects.foundation.domain)
            implementation(projects.foundation.content)
            implementation(projects.foundation.designsystem)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.multiplatform.settings.noarg)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.multiplatform.settings.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
