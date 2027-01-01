plugins {
    alias(libs.plugins.keel.feature.api)
    // Only so the contract can say "this draws the screen" (a ScreenDesign): no components and no design system here.
    alias(libs.plugins.compose.compiler)
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(projects.foundation.navigation)
        api(libs.compose.runtime)
        // What a step is and what "All set" suggests: the contracts a project already implements.
        api(projects.foundation.onboarding)
        // Modifier: the onboarding frame places the step.
        api(libs.compose.ui)
    }
}
