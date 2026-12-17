plugins {
    alias(libs.plugins.keel.kmp.compose)
}

/**
 * What is common to every app: theme, startup (splash + initializers), session, login, sign-up and profile.
 * It exposes everything as `api` so each app's Metro graph sees its contributions.
 */
kotlin {
    sourceSets.commonMain.dependencies {
        api(projects.core.common)
        api(projects.core.domain)
        api(projects.core.data)
        api(projects.core.analytics)
        api(projects.core.activity)
        api(projects.core.moderation)
        api(projects.core.network)
        api(projects.core.content)
        api(projects.core.onboarding)
        api(projects.core.designsystem)
        api(projects.core.navigation)
        api(projects.core.startup)
        api(projects.core.auth)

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
}
