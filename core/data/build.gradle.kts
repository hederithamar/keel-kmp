plugins {
    alias(libs.plugins.keel.kmp.library)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(projects.core.domain)
        implementation(projects.core.startup)
        implementation(projects.core.network)
        implementation(libs.kotlinx.serialization.json)
        implementation(libs.multiplatform.settings.noarg)
    }
}

kotlin {
    sourceSets.commonTest.dependencies {
        // FakeFirestore (core:testing depends on core:data: only in tests, so no cycle between app modules).
        implementation(projects.core.testing)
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
