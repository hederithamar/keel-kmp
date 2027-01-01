package dev.keel.foundation.notifications

import dev.keel.foundation.common.Texts

import dev.keel.foundation.domain.NoAnalytics
import dev.keel.foundation.domain.AnalyticsTracker
import dev.keel.foundation.domain.AnalyticsEvents
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.UserProfileRepository
import dev.keel.foundation.model.NoticePreference
import dev.keel.foundation.navigation.screenDesign
import dev.keel.foundation.model.UserProfile
import dev.keel.foundation.onboarding.OnboardingStep
import dev.keel.foundation.onboarding.ProfileShortcut
import dev.keel.foundation.common.Outcome
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import kotlinx.coroutines.launch

/**
 * "Notices" in Profile › Your experience: which push notices the person receives (general ones, those of their branch,
 * those of their groups). It is saved in their account and [TopicSubscriptions] adjusts the topics right away. It is
 * not offered in onboarding (everything comes turned on); it only opens from its row. Without push on the platform, it
 * does not appear.
 *
 * When saving with any notice turned on, the phone's notification permission is requested: without it, what was
 * chosen here does not arrive. If the person denies it, it is saved anyway and the screen stays with a button to the
 * phone's settings.
 */
@Inject
@ContributesIntoSet(AppScope::class, binding = binding<OnboardingStep>())
class NoticesStep(
    private val profiles: UserProfileRepository,
    private val session: SessionRepository,
    private val topics: RemoteTopics,
    private val analytics: AnalyticsTracker = NoAnalytics,
) : OnboardingStep {
    override val id = "notices"
    override val order = 36
    override val available get() = topics.supported && session.currentUser.value != null

    override suspend fun isDone(seen: Set<String>) = true

    override suspend fun profileShortcut(): ProfileShortcut? {
        val profile = profiles.current() ?: return null
        return ProfileShortcut(title = Texts.Notifications.title, value = noticesLabel(profile), icon = "bell")
    }

    @Composable
    override fun Content(onDone: () -> Unit) {
        val profile = profiles.current()
        val saved = profile?.preferences?.notices ?: NoticePreference()
        var general by remember { mutableStateOf(saved.general) }
        var branch by remember { mutableStateOf(saved.branch) }
        var groups by remember { mutableStateOf(saved.groups) }
        var saving by remember { mutableStateOf(false) }
        var failed by remember { mutableStateOf(false) }
        var denied by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        val openSettings = rememberOpenNotificationSettings()
        // Saves the selection; closes only if the phone lets notices be shown (or if none is wanted).
        fun save(close: Boolean) {
            val current = profiles.current() ?: return
            saving = true
            failed = false
            scope.launch {
                val notices = NoticePreference(general = general, branch = branch, groups = groups)
                val result = profiles.setPreferences(current.preferences.copy(notices = notices))
                saving = false
                when {
                    result !is Outcome.Success -> failed = true
                    close -> onDone()
                }
            }
        }
        val ask = rememberNotificationPermission { granted ->
            analytics.track(AnalyticsEvents.NOTIFICATIONS_PERMISSION, mapOf("source" to "notices", "granted" to granted.toString()))
            denied = !granted
            save(close = granted)
        }
        val state = NoticesState(
            general = general,
            branch = branch,
            groups = groups,
            branchName = profile?.branch?.name,
            hasGroups = !profile?.groups.isNullOrEmpty(),
            saving = saving,
            failed = failed,
            denied = denied,
        )
        val actions = NoticesActions(
            onGeneral = { general = it },
            onBranch = { branch = it },
            onGroups = { groups = it },
            onSave = { if (!saving) { if (general || branch || groups) ask() else save(close = true) } },
            onOpenSettings = openSettings,
            onDone = onDone,
        )
        screenDesign<NoticesDesign>()?.Content(state, actions) ?: NoticesPage(state, actions)
    }
}

/** "All", "None" or the ones received ("General and your branch"). */
internal fun noticesLabel(profile: UserProfile): String {
    val n = profile.preferences.notices
    // Each combination is a complete text: the order and the conjunction ("and") change between languages.
    val summary = Texts.Notifications.Summary
    val step = Texts.Notifications.Step
    return when {
        n.general && n.branch && n.groups -> summary.all
        n.general && n.branch -> summary.generalAndBranch
        n.general && n.groups -> summary.generalAndGroups
        n.branch && n.groups -> summary.branchAndGroups
        n.general -> step.general
        n.branch -> step.branch
        n.groups -> step.groups
        else -> summary.none
    }
}
