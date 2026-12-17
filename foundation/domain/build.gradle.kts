plugins {
    alias(libs.plugins.keel.kmp.library)
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(projects.foundation.common)
        api(projects.foundation.model)
    }
    sourceSets.commonTest.dependencies {
        implementation(kotlin("test"))
    }
}
