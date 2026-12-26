plugins {
    alias(libs.plugins.keel.kmp.compose)
    alias(libs.plugins.kotlin.serialization)
}

/**
 * What is common to every app: theme, startup (splash + initializers), session, login, sign-up and profile.
 * It exposes everything as `api` so each app's Metro graph sees its contributions.
 */
kotlin {
    sourceSets.commonMain.dependencies {
        api(projects.foundation.common)
        api(projects.foundation.domain)
        api(projects.foundation.data)
        api(projects.foundation.analytics)
        api(projects.foundation.activity)
        api(projects.foundation.moderation)
        api(projects.foundation.network)
        api(projects.foundation.content)
        api(projects.foundation.onboarding)
        api(projects.foundation.designsystem)
        api(projects.foundation.navigation)
        api(projects.foundation.startup)
        api(projects.foundation.auth)

        api(projects.feature.startup.api)
        api(projects.feature.startup.impl)
        api(projects.feature.access.api)
        api(projects.feature.access.impl)
        api(projects.feature.login.api)
        api(projects.feature.login.impl)
        api(projects.feature.register.api)
        api(projects.feature.register.impl)
        api(projects.feature.profile.api)
        api(projects.feature.profile.impl)

        api(libs.androidx.navigation3.ui)
        implementation(libs.androidx.lifecycle.viewmodel.navigation3)
        api(libs.metrox.viewmodel.compose)
    }
    sourceSets.jvmTest.dependencies {
        implementation(kotlin("test"))
        implementation(libs.compose.ui.test)
        implementation(compose.desktop.currentOs)
        implementation(libs.kotlinx.serialization.core)
    }
}
