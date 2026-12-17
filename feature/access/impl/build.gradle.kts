plugins {
    alias(libs.plugins.keel.feature.impl)
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(projects.feature.access.api)
        implementation(projects.foundation.onboarding)
        implementation(projects.foundation.dashboard)
    }
    sourceSets.commonTest.dependencies {
        implementation(kotlin("test"))
        implementation(projects.foundation.testing)
        implementation(libs.kotlinx.coroutines.test)
    }
}
