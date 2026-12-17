plugins {
    alias(libs.plugins.keel.kmp.compose)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets.commonMain.dependencies {
        // The stack and the screen registry (without what draws them: that belongs to `apps:shell`).
        api(libs.androidx.navigation3.runtime)
        implementation(libs.kotlinx.serialization.core)
    }
    sourceSets.commonTest.dependencies {
        implementation(kotlin("test"))
        // SectionGate is tested with the real SectionLocks (the app connects it the same way).
        implementation(projects.foundation.domain)
        implementation(libs.kotlinx.serialization.json)
    }
}
