plugins {
    alias(libs.plugins.keel.feature.impl)
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(projects.feature.profile.api)
        implementation(projects.core.onboarding)
        implementation(projects.core.auth)
        implementation(projects.core.share)
        implementation(projects.core.content)
        // Profile with a session is a server dashboard (perfil.json) with its `profile.options` slot.
        implementation(projects.core.dashboard)
        implementation(projects.core.sdui)
    }
}
