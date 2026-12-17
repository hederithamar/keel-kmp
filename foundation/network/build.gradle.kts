plugins {
    alias(libs.plugins.keel.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.foundation.common)
            api(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.client.logging)
            implementation(libs.ktor.serialization.kotlinx.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.ktor.client.mock)
            implementation(libs.kotlinx.coroutines.test)
        }
        // HTTP engine per platform: httpEngine() (expect/actual) passes it explicitly to HttpClient.
        findByName("androidMain")?.dependencies { implementation(libs.ktor.client.okhttp) }
        // iosMain is created by the Kotlin hierarchy after this block: findByName cannot see it yet.
        matching { it.name == "iosMain" }.configureEach { dependencies { implementation(libs.ktor.client.darwin) } }
        findByName("jvmMain")?.dependencies { implementation(libs.ktor.client.okhttp) }
        findByName("wasmJsMain")?.dependencies { implementation(libs.ktor.client.js) }
    }
}
