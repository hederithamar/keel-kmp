plugins {
    alias(libs.plugins.keel.feature.impl)
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(projects.feature.profile.api)
        implementation(projects.foundation.onboarding)
        implementation(projects.foundation.auth)
        implementation(projects.foundation.share)
        implementation(projects.foundation.content)
        // Profile with a session is a server dashboard (perfil.json) with its `profile.options` slot.
        implementation(projects.foundation.dashboard)
        implementation(projects.foundation.sdui)
    }
}
