package dev.keel.apps.shell

import dev.keel.foundation.domain.AnalyticsTracker
import dev.keel.foundation.content.AppUpdates
import dev.keel.foundation.content.HostedContent

import dev.keel.foundation.domain.GuestModeRepository
import dev.keel.foundation.domain.MotionSettings
import dev.keel.foundation.domain.SessionRepository
import dev.zacsweers.metrox.viewmodel.ViewModelGraph

/**
 * What AppShell needs from any app graph. Each app declares its own
 * `@DependencyGraph(AppScope::class)` that extends this interface.
 */
interface ShellGraph : ViewModelGraph {
    /** What turns into a link inside a text (a project's citations, folios…); the first one goes into `LocalReferenceLinker`. */
    val referenceLinkers: Set<dev.keel.foundation.designsystem.component.ReferenceLinker>

    /** How the project wants the app to look: none (the base's look) or one. */
    val appLooks: Set<dev.keel.foundation.designsystem.theme.AppLook>

    /** The base's screens the project draws its own way: one per screen at most. */
    val screenDesigns: Set<dev.keel.foundation.navigation.ScreenDesign>

    val sessionRepository: SessionRepository

    /** Turned-off sections: the frame passes them to the design system (lock) and to navigation (SectionGate). */
    val sectionLocks: dev.keel.foundation.domain.SectionLocks
    val guestModeRepository: GuestModeRepository

    /** Profile › Animations: how much the app moves (the theme receives it). */
    val motionSettings: MotionSettings
    val languageSettings: dev.keel.foundation.domain.LanguageSettings
    val themeSettings: dev.keel.foundation.domain.ThemeSettings
    val featureFlags: dev.keel.foundation.domain.FeatureFlags

    /** What is published on Hosting; desktop uses it for "Refresh" (⌘R). */
    val hostedContent: HostedContent

    /** Whether this version of the app still works (`config/app.json`): it asks to update or notifies of a new one. */
    /** The welcome tour and the news on home (foundation/onboarding/tips). */
    val tips: dev.keel.foundation.onboarding.tips.Tips

    val appUpdates: AppUpdates

    /** Anonymous analytics: `screen_view` of each screen ([TrackScreens]). */
    val analytics: AnalyticsTracker

    /** The person's activity diary, on their phone: [TrackScreens] notes there each visit that counts. */
    val activity: dev.keel.foundation.activity.ActivityJournal

    /** The copy of the diary in the account: it brings theirs on entry and uploads what is pending when the app goes to the background. */
    val activitySync: dev.keel.foundation.activity.ActivitySync
}

/** With no recognizer contributed, the set stays empty and texts stay plain text. */
@dev.zacsweers.metro.ContributesTo(dev.zacsweers.metro.AppScope::class)
interface ReferenceLinkerBindings {
    @dev.zacsweers.metro.Multibinds(allowEmpty = true)
    val referenceLinkers: Set<dev.keel.foundation.designsystem.component.ReferenceLinker>
}
