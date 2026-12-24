package dev.keel.foundation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.keel.foundation.designsystem.model.HubNavItemModel
import dev.keel.foundation.domain.MyBranchRepository
import dev.keel.foundation.domain.SectionLocks
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.UserProfileRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the shared navigation draws: the title, the bell and the destinations (from the home screen's `nav`). */
data class AppNavState(
    val inbox: Pair<String, Int>? = null,
    /** What is on the left of the top bar and what it opens (from home's `location`: your branch, the app's name). */
    val title: String? = null,
    val titleAction: String? = null,
    /** The destinations in view, without the hidden ones. */
    val nav: List<HubNavItemModel> = emptyList(),
    /** The place of each destination in home's whole `nav`: it does not change when another one is hidden. */
    val places: Map<String, Int> = emptyMap(),
    val navMore: String? = null,
    /** Your name, for the avatar initial. */
    val userName: String = "",
    /** There is something new you have not seen: a dot on your avatar ([ProfileBadge]). */
    val profileNews: Boolean = false,
) {
    /** The id of the destination that opens [action], if it is in the navigation; null if it is not one. */
    fun destinationOf(action: String): String? = nav.firstOrNull { it.action == action }?.id
}

/**
 * The data for the app's navigation outside the hub ([HubNavHeader], [AppSideNav], [rememberHubSwipe]). The destinations
 * come from the home layout's `nav` (the server's last copy or the bundled one), so there is a single list for the whole app,
 * with the same ones home shows: without what is hidden or this app cannot open. Without a home with `nav`, there is no
 * navigation.
 */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class AppNavViewModel(
    private val definitions: Set<DashboardDefinition>,
    private val cache: DashboardLayoutCache,
    private val inboxes: Set<Inbox> = emptySet(),
    private val profileBadges: Set<ProfileBadge> = emptySet(),
    sessionRepository: SessionRepository,
    profiles: UserProfileRepository,
    // Not nullable: a `Type?` parameter is another key for DI (see DashboardViewModel).
    myBranch: MyBranchRepository = NoBranch,
    variableSources: Set<ScreenVariables> = emptySet(),
    private val sectionLocks: SectionLocks = SectionLocks(),
    private val appActions: AppActions = AppActions(),
) : ViewModel() {
    private val _state = MutableStateFlow(AppNavState())
    val state: StateFlow<AppNavState> = _state.asStateFlow()

    private val variables = LayoutVariables(sessionRepository, profiles, myBranch, variableSources)

    init {
        read()
        val changes = listOf(profiles.profile.drop(1), sectionLocks.locks.drop(1), myBranch.viewing) + variableSources.map { it.changes }
        viewModelScope.launch { changes.merge().collect { read() } }
        inboxes.firstOrNull()?.let { inbox ->
            viewModelScope.launch { inbox.unread.collect { n -> _state.update { it.copy(inbox = inbox.action to n) } } }
        }
        profileBadges.firstOrNull()?.let { badge ->
            viewModelScope.launch { badge.shown.collect { on -> _state.update { it.copy(profileNews = on) } } }
        }
    }

    private fun read() {
        val raw = cache.read(HOME) ?: definitions.firstOrNull { it.screenId == HOME }?.fallback
        val whole = raw?.let { ScreenLayoutParser.parse(it, variables.current(), variables.has()).layout }?.withReplacedNav(sectionLocks::isHidden)
        val hub = whole?.without { !appActions.opens(it) || sectionLocks.isHidden(it) }?.chrome as? HubChrome
        _state.update {
            it.copy(
                title = hub?.location?.label,
                titleAction = hub?.location?.action,
                nav = hub?.nav.orEmpty().map { item -> item.copy(after = null) },
                places = (whole?.chrome as? HubChrome)?.nav.orEmpty().withIndex().associate { (i, item) -> item.id to i },
                navMore = hub?.navMore,
                userName = variables.userName(),
            )
        }
    }

    private companion object {
        const val HOME = "home"
    }
}

/** The hub bar's key in the shared transition: the same in every segment, so that it does not move. */
internal const val HUB_BAR_KEY = "hub-bar"
