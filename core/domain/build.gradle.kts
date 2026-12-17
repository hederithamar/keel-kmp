plugins {
    alias(libs.plugins.keel.kmp.library)
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(projects.core.common)
        api(projects.core.model)
    }
    sourceSets.commonTest.dependencies {
        implementation(kotlin("test"))
    }
}
