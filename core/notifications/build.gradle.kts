plugins {
    alias(libs.plugins.keel.kmp.compose)
}

// Local notifications scheduled on the phone (no server): see LocalNotifier.
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.common)
            implementation(projects.core.domain)
            implementation(projects.core.model)
            implementation(projects.core.startup)
            // The personal channel: this phone's token in users/{uid}/devices (PushDevices).
            implementation(projects.core.data)
            implementation(libs.ktor.client.core)
            // "Notices" in Profile › Your experience: which topics to receive.
            implementation(projects.core.onboarding)
            implementation(projects.core.designsystem)
            implementation(libs.multiplatform.settings.noarg)
        }
        findByName("androidMain")?.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.work.runtime)
            // Re-check the exact alarms permission when returning from settings (LifecycleResumeEffect).
            implementation(libs.androidx.lifecycle.runtime.compose)
            // Push notices by topic (general, organization, branch, group).
            implementation(libs.firebase.messaging)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(projects.core.testing)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.multiplatform.settings.test)
        }
    }
}
