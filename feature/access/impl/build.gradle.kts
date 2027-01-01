plugins {
    alias(libs.plugins.keel.feature.impl)
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(projects.feature.access.api)
        // The brand wait: the project's startup screen, if it draws its own.
        implementation(projects.feature.startup.api)
        implementation(projects.foundation.onboarding)
        implementation(projects.foundation.dashboard)
    }
    sourceSets.commonTest.dependencies {
        implementation(kotlin("test"))
        implementation(projects.foundation.testing)
        implementation(libs.kotlinx.coroutines.test)
    }
    // The screens drawn for real (runComposeUiTest), with this computer's graphics engine.
    sourceSets.jvmTest.dependencies {
        implementation(libs.compose.ui.test)
        implementation(compose.desktop.currentOs)
        // Dispatchers.Main on the JVM (viewModelScope uses it).
        implementation(libs.kotlinx.coroutines.swing)
    }
}
