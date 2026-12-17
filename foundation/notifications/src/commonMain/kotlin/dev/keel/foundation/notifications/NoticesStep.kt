package dev.keel.foundation.notifications

import dev.keel.foundation.common.AppIdentity
import dev.keel.foundation.common.Texts

import dev.keel.foundation.domain.NoAnalytics
import dev.keel.foundation.domain.AnalyticsTracker
import dev.keel.foundation.domain.AnalyticsEvents
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.UserProfileRepository
import dev.keel.foundation.model.NoticePreference
import dev.keel.foundation.model.UserProfile
import dev.keel.foundation.onboarding.OnboardingStep
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.component.KeelSheetLabel
import dev.keel.foundation.designsystem.component.KeelTileRow
import dev.keel.foundation.designsystem.component.MOTIF_DOTS
import dev.keel.foundation.designsystem.component.KeelTileRowDivider
import dev.keel.foundation.designsystem.component.KeelTypeRowCard
import dev.keel.foundation.designsystem.component.TileSize
import dev.keel.foundation.onboarding.OnboardingPage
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
        val colors = KeelTheme.colors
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
        val branchName = profile?.branch?.name
        // On the sheet: the warning if the phone has notices turned off, the three notice types with their switch and an example.
        OnboardingPage(
            eyebrow = Texts.Notifications.Step.eyebrow,
            title = Texts.Notifications.Step.title,
            detail = Texts.Notifications.Step.detail,
            motif = MOTIF_DOTS,
            bottom = {
                if (denied) {
                    KeelButton(ButtonModel(Texts.Notifications.Step.openSettings), onClick = openSettings)
                    KeelButton(ButtonModel(Texts.Common.done, style = ButtonStyle.Text), onClick = onDone)
                } else {
                    KeelButton(
                        ButtonModel(Texts.Common.save, loading = saving),
                        onClick = { if (general || branch || groups) ask() else save(close = true) },
                    )
                }
            },
        ) {
            if (denied) {
                Text(
                    Texts.Notifications.Step.denied(AppIdentity.NAME),
                    style = KeelTheme.typography.bodyMedium,
                    color = colors.error.color,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.error.color.copy(alpha = 0.08f))
                        .border(1.dp, colors.error.color.copy(alpha = 0.25f), RoundedCornerShape(16.dp)).padding(Spacing.m),
                )
            }
            KeelTypeRowCard {
                Toggle("megaphone", Texts.Notifications.Step.general, Texts.Notifications.Step.generalDetail, general) { general = it }
                KeelTileRowDivider()
                Toggle("home", Texts.Notifications.Step.branch, branchName?.let { Texts.Notifications.Step.branchDetail(it) } ?: Texts.Notifications.Step.branchNone, branch) { branch = it }
                KeelTileRowDivider()
                Toggle("people", Texts.Notifications.Step.groups, if (profile?.groups.isNullOrEmpty()) Texts.Notifications.Step.groupsNone else Texts.Notifications.Step.groupsDetail, groups) { groups = it }
            }
            if (failed) Text(Texts.Notifications.Step.saveFailed, style = KeelTheme.typography.bodySmall, color = colors.error.color)
            KeelSheetLabel(Texts.Notifications.Step.preview)
            SampleNotice(branchName)
        }
    }

    @Composable
    private fun Toggle(icon: String, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        KeelTileRow(title = title, icon = icon, detail = subtitle, onClick = { onChange(!checked) }) {
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }

    /** A sample notice, as it looks on the phone: from their branch if they already picked one. */
    @Composable
    private fun SampleNotice(branch: String?) {
        val colors = KeelTheme.colors
        KeelTypeRowCard {
            KeelTileRow(
                title = Texts.Notifications.Sample.title,
                eyebrow = Texts.Notifications.Sample.source(branch ?: AppIdentity.NAME),
                detail = Texts.Notifications.Sample.detail,
                leading = {
                    Box(Modifier.size(TileSize).clip(RoundedCornerShape(9.dp)).background(colors.brand.color), contentAlignment = Alignment.Center) {
                        Text(AppIdentity.NAME.take(4), style = KeelTheme.typography.labelSmall, color = colors.brandAccent.color)
                    }
                },
            )
        }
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
