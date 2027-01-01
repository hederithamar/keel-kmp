plugins {
    alias(libs.plugins.keel.feature.impl)
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(projects.feature.startup.api)
        implementation(projects.foundation.startup)
    }
    // The screens drawn for real (runComposeUiTest), with this computer's graphics engine.
    sourceSets.jvmTest.dependencies {
        implementation(libs.compose.ui.test)
        implementation(compose.desktop.currentOs)
        // Dispatchers.Main on the JVM (viewModelScope uses it).
        implementation(libs.kotlinx.coroutines.swing)
    }
}
