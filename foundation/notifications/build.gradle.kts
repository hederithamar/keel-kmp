plugins {
    alias(libs.plugins.keel.kmp.compose)
}

// Local notifications scheduled on the phone (no server): see LocalNotifier.
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.foundation.common)
            implementation(projects.foundation.domain)
            implementation(projects.foundation.model)
            implementation(projects.foundation.startup)
            // The personal channel: this phone's token in users/{uid}/devices (PushDevices).
            implementation(projects.foundation.data)
            implementation(libs.ktor.client.core)
            // "Notices" in Profile › Your experience: which topics to receive.
            implementation(projects.foundation.onboarding)
            implementation(projects.foundation.designsystem)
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
            implementation(projects.foundation.testing)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.multiplatform.settings.test)
        }
    }
}
