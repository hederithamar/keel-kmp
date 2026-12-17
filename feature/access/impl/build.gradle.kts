plugins {
    alias(libs.plugins.keel.feature.impl)
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(projects.feature.access.api)
        implementation(projects.core.onboarding)
        implementation(projects.core.dashboard)
    }
    sourceSets.commonTest.dependencies {
        implementation(kotlin("test"))
        implementation(projects.core.testing)
        implementation(libs.kotlinx.coroutines.test)
    }
}
