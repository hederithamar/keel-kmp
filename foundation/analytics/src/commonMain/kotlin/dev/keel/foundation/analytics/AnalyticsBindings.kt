package dev.keel.foundation.analytics

import dev.keel.foundation.domain.AnalyticsTracker
import dev.keel.foundation.domain.CrashReporter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Multibinds
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

/** This platform's analytics: Firebase Analytics on Android and iOS (if the app started Firebase); otherwise, the log. */
internal expect fun platformTracker(): AnalyticsTracker

/** This platform's crash reporting: Crashlytics on Android and iOS (if the app started Firebase); otherwise, the log. */
internal expect fun platformCrashReporter(): CrashReporter

@BindingContainer
@ContributesTo(AppScope::class)
interface AnalyticsBindings {
    /**
     * The error-reporting destinations the project adds (Sentry, Bugsnag, its own): each one is a
     * [CrashReporter] contributed with `@Provides @IntoSet` from its own module. Empty in the base.
     */
    @Multibinds(allowEmpty = true)
    val extraCrashReporters: Set<CrashReporter>

    companion object {
        @Provides
        @SingleIn(AppScope::class)
        fun provideAnalyticsTracker(): AnalyticsTracker = platformTracker()

        /** The one the app uses: the platform's and, in addition, the ones the project contributed. */
        @Provides
        @SingleIn(AppScope::class)
        fun provideCrashReporter(extra: Set<CrashReporter>): CrashReporter =
            if (extra.isEmpty()) platformCrashReporter() else CrashReporters(listOf(platformCrashReporter()) + extra)
    }
}
