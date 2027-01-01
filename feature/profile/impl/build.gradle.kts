plugins {
    alias(libs.plugins.keel.feature.impl)
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(projects.feature.profile.api)
        // The brand wait: the project's startup screen, if it draws its own.
        implementation(projects.feature.startup.api)
        implementation(projects.foundation.onboarding)
        implementation(projects.foundation.auth)
        implementation(projects.foundation.share)
        implementation(projects.foundation.content)
        // Profile with a session is a server dashboard (perfil.json) with its `profile.options` slot.
        implementation(projects.foundation.dashboard)
        implementation(projects.foundation.sdui)
    }
    // The screens drawn for real (runComposeUiTest), with this computer's graphics engine.
    sourceSets.jvmTest.dependencies {
        implementation(libs.compose.ui.test)
        implementation(compose.desktop.currentOs)
        // Dispatchers.Main on the JVM (viewModelScope uses it).
        implementation(libs.kotlinx.coroutines.swing)
    }
}
