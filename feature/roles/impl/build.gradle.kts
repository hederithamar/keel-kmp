plugins {
    alias(libs.plugins.keel.feature.impl)
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(projects.feature.roles.api)
        // Pass the code through the phone's share menu.
        implementation(projects.foundation.share)
    }
}
