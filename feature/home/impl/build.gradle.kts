plugins {
    alias(libs.plugins.keel.feature.impl)
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(projects.feature.home.api)
        implementation(projects.foundation.dashboard)
    }
}
