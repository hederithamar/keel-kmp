plugins {
    alias(libs.plugins.keel.feature.api)
    // Only so the contract can say "this draws the screen" (a ScreenDesign): no components and no design system here.
    alias(libs.plugins.compose.compiler)
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(projects.foundation.navigation)
        api(libs.compose.runtime)
        api(projects.foundation.model)
        api(projects.foundation.onboarding)
    }
}
