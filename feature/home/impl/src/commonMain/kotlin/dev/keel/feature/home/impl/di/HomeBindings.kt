package dev.keel.feature.home.impl.di

import dev.keel.foundation.dashboard.DashboardDefinition
import dev.keel.feature.home.impl.dashboard.AllDashboard
import dev.keel.feature.home.impl.dashboard.HomeDashboard
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides

/** Registers the hub as a dashboard. The verticals it shows come from the app's `FeatureEntry` items. */
@BindingContainer
@ContributesTo(AppScope::class)
object HomeBindings {
    @Provides
    @IntoSet
    fun provideHomeDashboard(): DashboardDefinition =
        DashboardDefinition(HomeDashboard.SCREEN_ID) { HomeDashboard.LAYOUT }

    /** "All": everything the app has, with a filter and "What you use most". */
    @Provides
    @IntoSet
    fun provideAllDashboard(): DashboardDefinition =
        DashboardDefinition(AllDashboard.SCREEN_ID) { AllDashboard.LAYOUT }
}
