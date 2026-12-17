plugins {
    alias(libs.plugins.keel.kmp.compose)
    alias(libs.plugins.kotlin.serialization)
}

/**
 * What the access screens (sign-in and sign-up) have in common:
 * - The brand background with the message (today's or a campaign from `config/auth.json`) and the form sheet
 *   (AuthScaffold).
 * - "Continue with Google": the standard button and each platform's native ID token.
 * - "Continue with Apple": the system sheet on iPhone; on Android and desktop, the site's auth/apple/ page.
 */
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.foundation.common)
            api(projects.foundation.model)
            implementation(projects.foundation.content)
            // The day-change notice (the sign-in campaign is recalculated at midnight).
            implementation(projects.foundation.domain)
            implementation(projects.foundation.designsystem)
            implementation(projects.foundation.startup)
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
            implementation(libs.ktor.client.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.multiplatform.settings.noarg)
        }
        commonTest.dependencies {
            implementation(libs.ktor.client.mock)
            implementation(libs.multiplatform.settings.test)
        }
        findByName("androidMain")?.dependencies {
            implementation(libs.androidx.credentials)
            implementation(libs.androidx.credentials.play.services)
            implementation(libs.googleid)
        }
    }
}
