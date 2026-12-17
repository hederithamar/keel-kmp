plugins {
    alias(libs.plugins.keel.kmp.library)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(projects.foundation.domain)
        implementation(projects.foundation.startup)
        implementation(projects.foundation.network)
        implementation(libs.kotlinx.serialization.json)
        implementation(libs.multiplatform.settings.noarg)
    }
}

kotlin {
    sourceSets.commonTest.dependencies {
        // FakeFirestore (foundation:testing depends on foundation:data: only in tests, so no cycle between app modules).
        implementation(projects.foundation.testing)
        implementation(libs.multiplatform.settings.test)
        implementation(libs.ktor.client.mock)
        implementation(libs.ktor.client.content.negotiation)
        implementation(libs.ktor.serialization.kotlinx.json)
    }
}

kotlin {
    // RoleGrantsEmulatorTest: the real client against the Firestore emulator (backend/firebase/tests/run.sh).
    sourceSets.findByName("jvmTest")?.dependencies { implementation(libs.ktor.client.okhttp) }
}
