plugins {
    alias(libs.plugins.keel.kmp.library)
}

/**
 * The person's activity journal: what they opened and for how long, as per-day counters kept on their phone, with a
 * copy in their account. The rules for what counts live in a single catalog
 * ([dev.keel.foundation.activity.ActivityRules]). This is not the anonymous analytics (foundation:analytics): it belongs to the
 * person and only they see it.
 */
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.foundation.common)
            implementation(projects.foundation.data)
            implementation(projects.foundation.domain)
            implementation(projects.foundation.model)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.ktor.client.core)
            implementation(libs.multiplatform.settings.noarg)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.multiplatform.settings.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
    }
}
