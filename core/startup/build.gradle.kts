plugins {
    alias(libs.plugins.keel.kmp.library)
}

/**
 * Startup contract: any module (core or vertical) contributes its [dev.keel.core.startup.Initializer]s
 * to the graph and the splash runs them. No UI, so that it can be tested on the JVM.
 */
kotlin {
    sourceSets.commonMain.dependencies {
        api(projects.core.model)
    }
}
