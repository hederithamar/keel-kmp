package dev.keel.foundation.dashboard

import dev.keel.foundation.domain.SectionLocks

import kotlin.time.Clock
import dev.keel.foundation.common.AppTime
import dev.keel.foundation.common.DebugOverrides
import dev.keel.foundation.common.CivilDate
import dev.keel.foundation.domain.AnalyticsEvents
import dev.keel.foundation.sdui.home.TabsSection
import dev.keel.foundation.sdui.home.SlotSection
import androidx.lifecycle.ViewModel
import dev.keel.foundation.content.HostedContent
import androidx.lifecycle.viewModelScope
import dev.keel.foundation.model.ActionUri
import dev.keel.foundation.designsystem.model.VerticalItemModel
import dev.keel.foundation.domain.AnalyticsTracker
import dev.keel.foundation.domain.NoAnalytics
import dev.keel.foundation.domain.MyBranchRepository
import dev.keel.foundation.model.SavedItem
import dev.keel.foundation.domain.SavedRepository
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.UserProfileRepository
import dev.keel.foundation.navigation.FeatureEntry
import dev.keel.foundation.sdui.home.HomeSection
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    /** null until the chrome is known (no bundled layout or response yet). */
    val chrome: ScreenChrome? = null,
    val sections: List<HomeSection> = emptyList(),
    /** Shape of the skeletons while loading: the bundled layout's sections. */
    val placeholder: List<HomeSection> = emptyList(),
    /** Active tab per tabs section (section id → tab id). */
    val selectedTabs: Map<String, String> = emptyMap(),
    val isLoading: Boolean = true,
    /** Neither the server nor the bundled layout worked. */
    val failed: Boolean = false,
    /** What the parser skipped (to debug the contract with the backend). */
    val skipped: List<String> = emptyList(),
    /** "Pull to refresh" in progress. */
    val refreshing: Boolean = false,
    /** The app's inbox (the hub's bell): its action and how many are unread; null if the app has none. */
    val inbox: Pair<String, Int>? = null,
    /** null = this screen is not saveable; otherwise, whether it is already in Profile › Saved. */
    val saved: Boolean? = null,
    /** Your name, for the bar avatar's initials. It does not leave the phone. */
    val userName: String = "",
    /** There is something new you have not seen: a dot on your avatar ([ProfileBadge]). */
    val profileNews: Boolean = false,
) {
    /** Skeletons only on the first load; when refreshing the previous content stays. */
    val showSkeletons: Boolean get() = isLoading && sections.isEmpty()
}

/**
 * One ViewModel for any dashboard (hub or vertical). It does not know which screen it is until [load]:
 * 1. Shows the chrome of the last good saved layout (or the bundled one) and skeletons shaped like its sections.
 * 2. Requests the layout from the server. If it arrives fine, it saves it in [cache] for next time.
 * 3. If it fails or is not understood, it uses the saved one and, if there is none, the bundled one.
 * 4. If there is none, it ends in an error with "Reintentar".
 * With the `hub` chrome, it matches the layout's verticals against the installed ones ([FeatureEntry]).
 *
 * Layout variables (`{{user.firstName}}`, `{{user.branch.name|Elige tu sucursal}}`…): they come from the profile
 * ([UserProfileRepository]) or, while it has not loaded, from the sign-in. If the profile changes, the layout is
 * resolved again.
 */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class DashboardViewModel(
    private val sessionRepository: SessionRepository,
    private val profiles: UserProfileRepository,
    private val source: DashboardLayoutSource,
    private val definitions: Set<DashboardDefinition>,
    entries: Set<FeatureEntry>,
    private val cache: DashboardLayoutCache,
    private val analytics: AnalyticsTracker = NoAnalytics,
    // Not nullable: a `Type?` parameter is another key for DI and would always stay at its default value.
    private val myBranch: MyBranchRepository = NoBranch,
    private val variableSources: Set<ScreenVariables> = emptySet(),
    private val content: HostedContent = NoContent,
    private val slots: Set<ScreenSlot> = emptySet(),
    private val savedItems: SavedRepository = NoSaved,
    private val inboxes: Set<Inbox> = emptySet(),
    private val profileBadges: Set<ProfileBadge> = emptySet(),
    private val usage: UsageCounter = NoUsage,
    private val featuredSources: Set<ScreenFeatured> = emptySet(),
    private val sectionLocks: SectionLocks = SectionLocks(),
    /** What the app cannot open is not drawn (e.g. an app without search); without it, everything. */
    private val appActions: AppActions = AppActions(),
) : ViewModel() {

    private val installed = entries.sortedBy { it.order }

    private val _state = MutableStateFlow(DashboardUiState())
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()

    private var screenId: String? = null
    private var loadJob: Job? = null

    /** The text (with its {{variables}}) of the layout being shown, to resolve it again. */
    private var shownRaw: String? = null

    init {
        viewModelScope.launch {
            profiles.profile.collect {
                _state.update { it.copy(userName = userName()) }
                resolveAgain()
            }
        }
        // The one being viewed (it also changes when the main one changes).
        viewModelScope.launch { myBranch.viewing.collect { resolveAgain() } }
        // Hiding or showing a section (`config/sections.json`) removes or restores its shortcuts without reopening the screen.
        viewModelScope.launch { sectionLocks.locks.drop(1).collect { resolveAgain() } }
        variableSources.forEach { source -> viewModelScope.launch { source.changes.collect { resolveAgain() } } }
        slots.forEach { slot -> viewModelScope.launch { slot.changes.collect { resolveAgain() } } }
        featuredSources.forEach { source -> viewModelScope.launch { source.changes.collect { resolveAgain() } } }
        inboxes.firstOrNull()?.let { inbox ->
            viewModelScope.launch { inbox.unread.collect { n -> _state.update { it.copy(inbox = inbox.action to n) } } }
        }
        profileBadges.firstOrNull()?.let { badge ->
            viewModelScope.launch { badge.shown.collect { on -> _state.update { it.copy(profileNews = on) } } }
        }
        // A deploy changed this screen (the manifest says so): it is requested again.
        viewModelScope.launch {
            content.changes.collect { paths -> screenId?.let { if (HostedDashboardLayoutSource.path(it) in paths) refresh() } }
        }
    }

    /** Idempotent: the screen calls it on entering; it only loads the first time (or if the id changes). */
    /** Content screens can be saved (Profile › Saved); the hub and the verticals cannot. */
    fun enableSaving() {
        val id = screenId ?: return
        if (_state.value.saved != null || savedItems === NoSaved) return
        val itemId = SavedItem.idFor(ActionUri.screen(id))
        _state.update { it.copy(saved = savedItems.items.value.any { s -> s.id == itemId }) }
        viewModelScope.launch {
            savedItems.items.collect { items -> _state.update { it.copy(saved = items.any { s -> s.id == itemId }) } }
        }
    }

    fun toggleSaved() {
        val id = screenId ?: return
        val title = (_state.value.chrome as? SimpleChrome)?.title?.takeIf { it.isNotBlank() } ?: return
        val action = ActionUri.screen(id)
        viewModelScope.launch {
            savedItems.toggle(SavedItem(SavedItem.idFor(action), SavedItem.SCREEN, title, action = action, savedAt = 0))
        }
    }

    fun load(screenId: String) {
        if (this.screenId == screenId) return
        this.screenId = screenId
        // The bundled chrome is set right away, without waiting for the coroutine: the first frame has a title and hero.
        val offline = cachedLayout(screenId) ?: bundledLayout(screenId)
        shownRaw = null
        // The bell does not belong to the screen: it is kept when switching screens (its flow does not emit again).
        _state.update { DashboardUiState(chrome = offline?.chrome, placeholder = offline?.sections.orEmpty(), inbox = it.inbox, userName = userName(), profileNews = it.profileNews) }
        refresh()
    }

    fun refresh() {
        val id = screenId ?: return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, failed = false) }

            val raw = try {
                source.fetch(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            val remote = raw?.let { ScreenLayoutParser.parse(it, variables()) }
            // The original text (with its {{variables}}) is saved, not the one already resolved for this user.
            if (raw != null && remote?.layout != null) cache.write(id, raw)
            val shown = (if (remote?.layout != null) raw else null) ?: cache.read(id)?.takeIf { parse(it) != null }
                ?: definitions.firstOrNull { it.screenId == id }?.fallback
            val layout = shown?.let(::parse)
            shownRaw = shown.takeIf { layout != null }
            _state.update { current ->
                if (layout == null) {
                    analytics.track(AnalyticsEvents.LOAD_ERROR, mapOf("screen" to id))
                    current.copy(isLoading = false, failed = true, skipped = remote?.skipped.orEmpty())
                } else {
                    current.copy(
                        chrome = layout.chrome,
                        sections = layout.sections,
                        isLoading = false,
                        skipped = remote?.skipped.orEmpty(),
                    )
                }
            }
        }
    }

    /** Pull to refresh: checks the manifest now (without waiting for its validity) and loads again. */
    fun pullToRefresh() {
        if (_state.value.refreshing) return
        _state.update { it.copy(refreshing = true) }
        viewModelScope.launch {
            try {
                content.sync(force = true)
                refresh()
                loadJob?.join()
            } finally {
                _state.update { it.copy(refreshing = false) }
            }
        }
    }

    fun selectTab(sectionId: String, tabId: String) {
        _state.update { it.copy(selectedTabs = it.selectedTabs + (sectionId to tabId)) }
    }

    /** Records a tap (anonymous analytics): what was opened, from which screen and by which path. */
    /** An action from a slot's sections (`ScreenSlot.onAction`); true if any handled it. */
    fun slotAction(action: String): Boolean = slots.any { it.onAction(action) }

    fun trackAction(action: String, kind: String, from: String = "section") {
        // For "Lo que más usas" (only on the phone); the order changes the next time the screen opens.
        usage.count(action)
        analytics.track(AnalyticsEvents.ACTION, mapOf("screen" to screenId.orEmpty(), "action" to action, "kind" to kind, "from" to from))
        // Something people tap that the app does not have yet: it says which content is missing.
        if (kind == "unavailable") analytics.track(AnalyticsEvents.CONTENT_UNAVAILABLE, mapOf("screen" to screenId.orEmpty(), "target" to action))
    }

    /** The vertical's route if the app includes it; null if not. */
    fun routeFor(verticalId: String): androidx.navigation3.runtime.NavKey? = installed.firstOrNull { it.id == verticalId }?.route

    /** With the new profile, the same layout resolved again (name, address…). */
    private fun resolveAgain() {
        val layout = shownRaw?.let(::parse) ?: return
        _state.update { it.copy(chrome = layout.chrome, sections = layout.sections) }
    }

    private fun userName(): String =
        profiles.current()?.name?.takeIf { it.isNotBlank() } ?: sessionRepository.currentUser.value?.name.orEmpty()

    private fun variables(): Map<String, String> = buildMap {
        val profile = profiles.current()
        val name = userName()
        put("user.name", name)
        put("user.firstName", name.substringBefore(" "))
        // Profile: the hero's initial and the email (resolved on the phone; they go nowhere).
        put("user.initial", name.trim().take(1).uppercase())
        put("user.email", sessionRepository.currentUser.value?.email.orEmpty())
        profile?.address?.let { address ->
            put("user.address.label", address.label)
            put("user.address.line", address.line)
        }
        profile?.let { put("user.tier", it.tier) }
        // Their branch: the one being viewed (one of theirs). With none, the layout uses its default text
        // (`{{user.branch.name|Elige tu sucursal}}`).
        myBranch.viewingNow()?.let { branch ->
            put("user.branch.name", branch.name)
            branch.organization?.let { put("user.branch.organization", it) }
        }
        variableSources.forEach { putAll(it.current()) }
    }

    private fun parse(raw: String): ScreenLayout? =
        ScreenLayoutParser.parse(
            raw,
            variables(),
            has = if (myBranch.viewingNow() != null) setOf(ScreenLayoutParser.BRANCH) else emptySet(),
            hidden = { sectionLocks.isHidden(it) || !appActions.opens(it) },
        ).layout?.withinReach(appActions)?.withInstalledVerticals()?.withSlots(slots)?.withUsage(usage.counts())

    /** Today in the app's time zone; in debug, the test date ([DebugOverrides.today]) wins. */
    private fun today(): Long = DebugOverrides.today?.let(CivilDate::epochDayOf) ?: AppTime.day(Clock.System.now().epochSeconds)

    private fun cachedLayout(screenId: String): ScreenLayout? = cache.read(screenId)?.let(::parse)

    private fun bundledLayout(screenId: String): ScreenLayout? =
        definitions.firstOrNull { it.screenId == screenId }?.fallback?.let(::parse)

    private fun ScreenLayout.withInstalledVerticals(): ScreenLayout = when (val current = chrome) {
        is HubChrome -> copy(
            chrome = current.copy(
                verticals = mergeVerticals(current.verticals),
                featured = withAppFeatured(current.featured, featuredSources.filter { it.screenId == screenId }.flatMap { it.current() }),
            ).featuredOn(today()),
        )
        is SimpleChrome -> this
    }

    /**
     * The server's in its order + the installed ones that were missing. A server vertical is disabled if the app does
     * not have its module, unless it is a content one (its action is `screen/…`: the server builds it, no module needed).
     */
    private fun mergeVerticals(fromServer: List<VerticalItemModel>): List<VerticalItemModel> {
        val installedIds = installed.map { it.id }.toSet()
        val serverIds = fromServer.map { it.id }.toSet()
        val known = fromServer.map { item ->
            val isContent = item.action?.let { ActionUri.screenId(it) } != null
            item.copy(enabled = item.enabled && (isContent || item.id in installedIds))
        }
        val missing = installed.filter { it.id !in serverIds }.map { entry ->
            VerticalItemModel(id = entry.id, title = entry.title, artwork = entry.emoji, action = ActionUri.vertical(entry.id))
        }
        return known + missing
    }
}

private object NoContent : HostedContent {
    override val changes: kotlinx.coroutines.flow.SharedFlow<Set<String>> = kotlinx.coroutines.flow.MutableSharedFlow()
    override fun cached(path: String): String? = null
    override suspend fun get(path: String): String? = null
    override suspend fun sync(force: Boolean) = Unit
}


private object NoSaved : SavedRepository {
    override val items: StateFlow<List<SavedItem>> = MutableStateFlow(emptyList())
    override suspend fun toggle(item: SavedItem) = false
    override suspend fun remove(id: String) = Unit
}

internal object NoBranch : MyBranchRepository {
    override val selected: kotlinx.coroutines.flow.Flow<dev.keel.foundation.model.BranchRef?> = kotlinx.coroutines.flow.flowOf(null)
    override fun current(): dev.keel.foundation.model.BranchRef? = null
    override suspend fun select(branch: dev.keel.foundation.model.BranchRef?) = dev.keel.foundation.common.Outcome.Success(Unit)
}

/**
 * Each [SlotSection] is replaced by what its [ScreenSlot] provides (also inside tabs); without anyone to fill it, it
 * is removed. That way the server decides where it goes and the feature supplies each person's content.
 */
internal fun ScreenLayout.withSlots(slots: Set<ScreenSlot>): ScreenLayout = copy(sections = sections.fill(slots))

private fun List<HomeSection>.fill(slots: Set<ScreenSlot>): List<HomeSection> = flatMap { section ->
    when (section) {
        is SlotSection -> slots.firstOrNull { it.slot == section.slot }?.sections(section.id, section.params).orEmpty()
        is TabsSection -> listOf(section.copy(tabs = section.tabs.map { it.copy(sections = it.sections.fill(slots)) }))
        else -> listOf(section)
    }
}
