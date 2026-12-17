package dev.keel.foundation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.keel.foundation.designsystem.model.HubNavItemModel
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.UserProfileRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the shared navigation draws: the bell and the destinations (from the home screen's `nav`). */
data class AppNavState(
    val inbox: Pair<String, Int>? = null,
    val nav: List<HubNavItemModel> = emptyList(),
    val navMore: String? = null,
    /** Your name, for the avatar initial. */
    val userName: String = "",
    /** There is something new you have not seen: a dot on your avatar ([ProfileBadge]). */
    val profileNews: Boolean = false,
)

/**
 * The data for the app's navigation outside the hub ([AppSideNav], [rememberHubSwipe]). The destinations come from
 * the home layout's `nav` (the server's last copy or the bundled one), so there is a single list for the whole app;
 * without a home with `nav`, there is no navigation.
 */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class AppNavViewModel(
    private val definitions: Set<DashboardDefinition>,
    private val cache: DashboardLayoutCache,
    private val inboxes: Set<Inbox> = emptySet(),
    private val profileBadges: Set<ProfileBadge> = emptySet(),
    private val sessionRepository: SessionRepository,
    private val profiles: UserProfileRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AppNavState())
    val state: StateFlow<AppNavState> = _state.asStateFlow()

    init {
        val raw = cache.read(HOME) ?: definitions.firstOrNull { it.screenId == HOME }?.fallback
        val hub = raw?.let { ScreenLayoutParser.parse(it, emptyMap()).layout?.chrome as? HubChrome }
        val name = profiles.current()?.name?.takeIf { it.isNotBlank() } ?: sessionRepository.currentUser.value?.name.orEmpty()
        _state.update { it.copy(nav = hub?.nav.orEmpty().map { item -> item.copy(after = null) }, navMore = hub?.navMore, userName = name) }
        inboxes.firstOrNull()?.let { inbox ->
            viewModelScope.launch { inbox.unread.collect { n -> _state.update { it.copy(inbox = inbox.action to n) } } }
        }
        profileBadges.firstOrNull()?.let { badge ->
            viewModelScope.launch { badge.shown.collect { on -> _state.update { it.copy(profileNews = on) } } }
        }
    }

    private companion object {
        const val HOME = "home"
    }
}

/** The hub bar's key in the shared transition: the same in every segment, so that it does not move. */
internal const val HUB_BAR_KEY = "hub-bar"
