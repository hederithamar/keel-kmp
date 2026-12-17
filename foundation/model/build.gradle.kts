plugins {
    alias(libs.plugins.keel.kmp.library)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(libs.kotlinx.serialization.core)
    }
    sourceSets.commonTest.dependencies {
        implementation(kotlin("test"))
    }
}
