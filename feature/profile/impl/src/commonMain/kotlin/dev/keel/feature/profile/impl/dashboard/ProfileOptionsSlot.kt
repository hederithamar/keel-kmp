package dev.keel.feature.profile.impl.dashboard

import dev.keel.feature.profile.api.ProfileGroup
import dev.keel.feature.profile.api.ProfileOption
import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.AppContact
import dev.keel.foundation.common.AppIdentity
import dev.keel.foundation.common.AppVersion
import dev.keel.foundation.common.PrivacyPolicy
import dev.keel.foundation.content.HostedContent
import dev.keel.foundation.dashboard.DashboardDefinition
import dev.keel.foundation.dashboard.ScreenSlot
import dev.keel.foundation.dashboard.ScreenVariables
import dev.keel.foundation.designsystem.model.OptionModel
import dev.keel.foundation.domain.SavedRepository
import dev.keel.foundation.domain.UserProfileRepository
import dev.keel.foundation.onboarding.OnboardingStep
import dev.keel.foundation.onboarding.ProfileShortcut
import dev.keel.foundation.onboarding.tips.Tips
import dev.keel.foundation.sdui.home.HomeSection
import dev.keel.foundation.sdui.home.OptionGroupSection
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What the app gave Profile: each row that opens something of the app only shows if the app carries it (an app without "My
 * roles" does not show it). `ProfileScreen` writes it when opened; [ProfileOptionsSlot] reads it.
 */
@Inject
@SingleIn(AppScope::class)
class ProfileCapabilities {
    internal val value = MutableStateFlow(Capabilities())

    /** Every time Profile opens: the shortcuts are recomputed (what was chosen in a step may have changed). */
    internal val refreshes = MutableStateFlow(0)

    internal fun refresh() = refreshes.update { it + 1 }

    internal data class Capabilities(
        val saved: Boolean = false,
        val news: Boolean = false,
        val roles: Boolean = false,
        val steps: Boolean = false,
        val hidden: Boolean = false,
    )
}

/**
 * The `profile.options` slot of Profile: each group (`params.group`) as an [OptionGroupSection], assembled with the
 * person's data. The shortcuts of the onboarding steps (your branch, your groups, notices…) are distributed by group
 * according to their id; a step that is not in [BRANCH] or [NOTICES] goes to "The app".
 *
 * ```json
 * {"type": "slot", "id": "tu-sucursal", "slot": "profile.options", "params": {"group": "branch", "title": "Tu sucursal"}}
 * ```
 *
 * Groups: `yours` (tiles: Saved, What's new), `branch`, `service` (My roles), `notices`, `app`
 * (with Hidden content, Help and Privacy) and `account` (Sign out, Delete my account and the version). The `profile/…`
 * actions are handled by `ProfileScreen`; help and privacy are links.
 */
internal class ProfileOptionsSlot(
    private val steps: Set<OnboardingStep>,
    private val saved: SavedRepository,
    private val profiles: UserProfileRepository,
    private val tips: Tips,
    private val content: HostedContent,
    private val capabilities: ProfileCapabilities,
) : ScreenSlot, ProfileGroups {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** What is computed off the thread (steps and news are suspend): it is saved and requested again. */
    private val snapshot = MutableStateFlow(Snapshot())

    private data class Snapshot(val shortcuts: List<Pair<String, ProfileShortcut>> = emptyList(), val unseenNews: Int? = null)

    init {
        scope.launch { profiles.profile.collect { refresh() } }
        scope.launch { capabilities.refreshes.collect { refresh() } }
        // You saw, opened or closed something new: the "What's new" number is counted again.
        scope.launch { tips.changes.collect { refresh() } }
    }

    /** On returning to Profile: what was chosen in a step (reminder, animations) does not live in the account's profile. */
    fun refresh() {
        scope.launch {
            val shortcuts = steps.filter { it.available }.sortedBy { it.order }.mapNotNull { step -> step.profileShortcut()?.let { step.id to it } }
            val news = tips.whatsNew().takeIf { it.isNotEmpty() }?.count { it.unseen }
            snapshot.update { Snapshot(shortcuts, news) }
        }
    }

    override val slot = SLOT

    override val changes: Flow<Unit> = combine(snapshot, saved.items, capabilities.value) { _, _, _ -> }

    /** Under your name in the hero (`{{profile.lead|}}`): your branch and your groups, if you already chose them ("Downtown · Sales"). */
    fun variables(): Map<String, String> = buildMap {
        fun chosen(id: String) = snapshot.value.shortcuts.firstOrNull { it.first == id }?.second?.takeIf { it.chosen }?.value?.takeIf { it.isNotBlank() }
        listOfNotNull(chosen(BRANCH_STEP), chosen(GROUPS_STEP)).joinToString(" · ").takeIf { it.isNotBlank() }
            ?.let { put("profile.lead", it) }
    }

    override val lead: String get() = variables()["profile.lead"].orEmpty()

    override val version: String get() = versionLine(content.release)

    /** The same groups as the packaged layout, in its order, as data: for a project that draws its own Profile. */
    override fun groups(): List<ProfileGroup> = listOf(
        GROUP_YOURS to Texts.Profile.yours,
        GROUP_BRANCH to Texts.Profile.Layout.branch,
        GROUP_SERVICE to Texts.Profile.Layout.role,
        GROUP_NOTICES to Texts.Profile.Layout.notices,
        GROUP_APP to Texts.Profile.Layout.app,
        GROUP_ACCOUNT to null,
    ).mapNotNull { (group, title) ->
        val options = sections(group, mapOf(PARAM_GROUP to group)).filterIsInstance<OptionGroupSection>().flatMap { it.items }.map { it.toOption() }
        if (options.isEmpty()) null else ProfileGroup(group, title, options)
    }

    override fun sections(sectionId: String): List<HomeSection> = sections(sectionId, emptyMap())

    override fun sections(sectionId: String, params: Map<String, String>): List<HomeSection> {
        val snap = snapshot.value
        return optionSections(
            sectionId = sectionId,
            params = params,
            can = capabilities.value.value,
            shortcuts = snap.shortcuts,
            unseenNews = snap.unseenNews,
            savedCount = saved.items.value.size,
            release = content.release,
        )
    }

    companion object {
        /**
         * What each group paints, without depending on repositories (so it can be tested): [shortcuts] are the steps'
         * shortcuts (id → row), [unseenNews] how many unseen news items (null = none current).
         */
        internal fun optionSections(
            sectionId: String,
            params: Map<String, String>,
            can: ProfileCapabilities.Capabilities,
            shortcuts: List<Pair<String, ProfileShortcut>>,
            unseenNews: Int?,
            savedCount: Int,
            release: String?,
        ): List<HomeSection> {
            val steps = if (can.steps) shortcuts else emptyList()
            val title = params[PARAM_TITLE]?.takeIf { it.isNotBlank() }
            val items: List<OptionModel> = when (params[PARAM_GROUP]) {
                GROUP_YOURS -> listOfNotNull(
                    OptionModel(
                        tag = "profile.saved",
                        title = Texts.Common.saved,
                        subtitle = Texts.Profile.Saved.tileSummary(savedCount),
                        icon = "bookmark",
                        tone = "campaign",
                        action = ACTION_SAVED,
                    ).takeIf { can.saved },
                    unseenNews?.let { unseen ->
                        OptionModel(
                            tag = "profile.whats-new",
                            title = Texts.Common.whatsNew,
                            subtitle = if (unseen > 0) Texts.Profile.News.tileUnseen else Texts.Profile.News.tileSeen,
                            count = unseen,
                            icon = "gift",
                            tone = "brand",
                            action = ACTION_NEWS,
                        )
                    }?.takeIf { can.news },
                )
                GROUP_BRANCH -> steps.filter { it.first in BRANCH }.map { (id, s) -> s.option(id, tone = "brand") }
                GROUP_SERVICE -> listOfNotNull(
                    OptionModel(
                        tag = "profile.my-roles",
                        title = Texts.Profile.Options.roles,
                        subtitle = Texts.Profile.Options.rolesDetail,
                        icon = "shield",
                        action = ACTION_ROLES,
                        style = OptionModel.STYLE_FEATURED,
                    ).takeIf { can.roles },
                )
                GROUP_NOTICES -> steps.filter { it.first in NOTICES }.map { (id, s) -> s.option(id, tone = "accent") }
                GROUP_APP -> steps.filter { it.first !in BRANCH && it.first !in NOTICES }.map { (id, s) -> s.option(id, tone = "neutral") } + listOfNotNull(
                    OptionModel(tag = "profile.content-hidden", title = Texts.Profile.Hidden.title, icon = "eye-off", tone = "neutral", action = ACTION_HIDDEN)
                        .takeIf { can.hidden },
                    OptionModel(tag = "profile.help", title = Texts.Profile.Options.help, icon = "mail", tone = "neutral", action = "mailto:${AppContact.EMAIL}"),
                    OptionModel(tag = "profile.privacy", title = Texts.Profile.Options.privacy, icon = "shield", tone = "neutral", action = PrivacyPolicy.URL),
                    // Next to the privacy notice: it is the same topic (what we store about you) and it is not destructive.
                    OptionModel(
                        tag = "profile.download-data",
                        title = Texts.Profile.Options.exportData,
                        subtitle = Texts.Profile.Options.exportDataDetail,
                        icon = "download",
                        tone = "neutral",
                        action = ACTION_EXPORT,
                    ),
                )
                GROUP_ACCOUNT -> listOf(
                    OptionModel(tag = "profile.sign-out", title = Texts.Common.signOut, action = ACTION_LOGOUT, style = OptionModel.STYLE_BUTTON),
                    OptionModel(
                        tag = "profile.delete-account",
                        title = Texts.Profile.Options.deleteAccount,
                        subtitle = Texts.Profile.Options.deleteAccountDetail,
                        action = ACTION_DELETE,
                        style = OptionModel.STYLE_DANGER,
                    ),
                )
                else -> emptyList()
            }
            if (items.isEmpty()) return emptyList()
            val footer = if (params[PARAM_GROUP] == GROUP_ACCOUNT) {
                versionLine(release)
            } else null
            val layout = if (params[PARAM_GROUP] == GROUP_YOURS) LAYOUT_TILES else null
            return listOf(OptionGroupSection(id = sectionId, title = title, items = items, layout = layout, footer = footer))
        }

        private fun versionLine(release: String?): String =
            release?.let { Texts.Profile.Options.versionWithContent(AppIdentity.NAME, AppVersion.label, it) } ?: "${AppIdentity.NAME} ${AppVersion.label}"

        private fun OptionModel.toOption() = ProfileOption(
            id = tag.orEmpty(),
            title = title,
            detail = subtitle,
            value = value,
            count = count,
            icon = icon,
            destructive = style == OptionModel.STYLE_DANGER,
            action = action.orEmpty(),
        )

        /** A step shortcut: a short value ("No", "All") goes in a pill; a long one ("Downtown, North"), as data. */
        private fun ProfileShortcut.option(stepId: String, tone: String): OptionModel {
            // A name (your branch, your groups) always goes as data, even if short.
            val pill = value.length <= PILL_MAX && stepId !in NAMED
            return OptionModel(
                tag = "profile.step.$stepId",
                title = title,
                subtitle = value.takeIf { !pill },
                value = value.takeIf { pill },
                icon = icon,
                tone = tone,
                action = "$ACTION_STEP$stepId",
            )
        }

        const val SLOT = "profile.options"
        const val PARAM_GROUP = "group"
        const val PARAM_TITLE = "title"
        const val GROUP_YOURS = "yours"
        const val GROUP_BRANCH = "branch"
        const val GROUP_SERVICE = "service"
        const val GROUP_NOTICES = "notices"
        const val GROUP_APP = "app"
        const val GROUP_ACCOUNT = "account"
        const val LAYOUT_TILES = "tiles"

        const val ACTION_NAME = "profile/name"
        const val ACTION_SAVED = "profile/saved"
        const val ACTION_NEWS = dev.keel.foundation.model.ActionUri.WHATS_NEW
        const val ACTION_ROLES = "profile/roles"
        const val ACTION_HIDDEN = "profile/hidden"
        const val ACTION_LOGOUT = "profile/logout"
        const val ACTION_DELETE = "profile/delete"
        const val ACTION_EXPORT = "profile/export"
        const val ACTION_STEP = "profile/step/"

        /** Up to this length the value of a shortcut goes in a pill ("Yes", "Off", "Automatic"). */
        const val PILL_MAX = 12

        private const val BRANCH_STEP = "branch"
        private const val GROUPS_STEP = "groups"

        /** The steps of "Your branch" and "Notices", by id (the rest go to "The app"). */
        val BRANCH = setOf(BRANCH_STEP, GROUPS_STEP)
        val NOTICES = setOf("notices")

        /** The steps whose value is a name: they go as data, not in a pill. */
        private val NAMED = setOf(BRANCH_STEP, GROUPS_STEP)
    }
}

/** What Profile offers, as data: what a project's `ProfileDesign` draws. */
interface ProfileGroups {
    val changes: Flow<Unit>

    /** What they chose, for under their name. */
    val lead: String
    val version: String
    fun groups(): List<ProfileGroup>

    fun snapshot(): Snapshot = Snapshot(lead, groups(), version)

    /** All of it now, and again each time something in it changes. */
    fun read(): Flow<Snapshot> = changes.map { snapshot() }

    class Snapshot(val lead: String, val groups: List<ProfileGroup>, val version: String)
}

internal object NoProfileGroups : ProfileGroups {
    override val changes: Flow<Unit> = emptyFlow()
    override val lead = ""
    override val version = ""
    override fun groups(): List<ProfileGroup> = emptyList()
}

internal class ProfileVariables(private val slot: ProfileOptionsSlot) : ScreenVariables {
    override val changes: Flow<Unit> = slot.changes
    override fun current(): Map<String, String> = slot.variables()
}

@BindingContainer
@ContributesTo(AppScope::class)
object ProfileDashboardBindings {
    @Provides
    @IntoSet
    fun provideProfileDashboard(): DashboardDefinition = DashboardDefinition(ProfileDashboard.SCREEN_ID) { ProfileDashboard.LAYOUT }

    // One per app: on creation it listens to the profile and computes the shortcuts.
    @Provides
    @SingleIn(AppScope::class)
    internal fun provideOptionsSlot(
        steps: Set<OnboardingStep>,
        saved: SavedRepository,
        profiles: UserProfileRepository,
        tips: Tips,
        content: HostedContent,
        capabilities: ProfileCapabilities,
    ): ProfileOptionsSlot = ProfileOptionsSlot(steps, saved, profiles, tips, content, capabilities)

    @Provides
    internal fun provideProfileGroups(slot: ProfileOptionsSlot): ProfileGroups = slot

    @Provides
    @IntoSet
    internal fun provideOptionsScreenSlot(slot: ProfileOptionsSlot): ScreenSlot = slot

    @Provides
    @IntoSet
    internal fun provideProfileVariables(slot: ProfileOptionsSlot): ScreenVariables = ProfileVariables(slot)
}
