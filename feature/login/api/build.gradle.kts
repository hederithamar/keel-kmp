plugins {
    alias(libs.plugins.keel.feature.api)
    // Only so the contract can say "this draws the screen" (LoginDesign): no components and no design system here.
    alias(libs.plugins.compose.compiler)
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(projects.foundation.common)
        api(libs.compose.runtime)
    }
}
