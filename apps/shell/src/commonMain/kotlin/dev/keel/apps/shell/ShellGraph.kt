package dev.keel.apps.shell

import dev.keel.core.domain.AnalyticsTracker
import dev.keel.core.content.AppUpdates
import dev.keel.core.content.HostedContent

import dev.keel.core.domain.GuestModeRepository
import dev.keel.core.domain.MotionSettings
import dev.keel.core.domain.SessionRepository
import dev.zacsweers.metrox.viewmodel.ViewModelGraph

/**
 * What AppShell needs from any app graph. Each app declares its own
 * `@DependencyGraph(AppScope::class)` that extends this interface.
 */
interface ShellGraph : ViewModelGraph {
    val sessionRepository: SessionRepository

    /** Turned-off sections: the frame passes them to the design system (lock) and to navigation (SectionGate). */
    val sectionLocks: dev.keel.core.domain.SectionLocks
    val guestModeRepository: GuestModeRepository

    /** Profile › Animations: how much the app moves (the theme receives it). */
    val motionSettings: MotionSettings
    val languageSettings: dev.keel.core.domain.LanguageSettings
    val themeSettings: dev.keel.core.domain.ThemeSettings
    val featureFlags: dev.keel.core.domain.FeatureFlags

    /** What is published on Hosting; desktop uses it for "Refresh" (⌘R). */
    val hostedContent: HostedContent

    /** Whether this version of the app still works (`config/app.json`): it asks to update or notifies of a new one. */
    /** The welcome tour and the news on home (core/onboarding/tips). */
    val tips: dev.keel.core.onboarding.tips.Tips

    val appUpdates: AppUpdates

    /** Anonymous analytics: `screen_view` of each screen ([TrackScreens]). */
    val analytics: AnalyticsTracker

    /** The person's activity diary, on their phone: [TrackScreens] notes there each visit that counts. */
    val activity: dev.keel.core.activity.ActivityJournal

    /** The copy of the diary in the account: it brings theirs on entry and uploads what is pending when the app goes to the background. */
    val activitySync: dev.keel.core.activity.ActivitySync
}
