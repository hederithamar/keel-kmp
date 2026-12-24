package dev.keel.foundation.dashboard

import dev.keel.foundation.designsystem.model.CampaignHeroModel
import dev.keel.foundation.designsystem.model.MediaModel
import dev.keel.foundation.designsystem.model.ShortcutCardModel
import dev.keel.foundation.domain.MyBranchRepository
import dev.keel.foundation.domain.SectionLocks
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.UserProfileRepository
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.model.SectionLock
import dev.keel.foundation.model.User
import dev.keel.foundation.model.UserProfile
import dev.keel.foundation.sdui.home.HomeSection
import dev.keel.foundation.sdui.home.ShortcutCardsSection
import dev.keel.foundation.sdui.home.TileGridSection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * What is hidden is removed from the complete screen (the server's, what each slot fills in and what the app features) and from
 * the navigation outside the hub, which has to offer the same as home.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ScreenReachTest {
    private val locks = SectionLocks()
    private fun hide(vararg keys: String) = locks.set(keys.associateWith { SectionLock(it, it, "", hidden = true) })

    private var raw = """{"chrome": {"type": "hub",
          "location": {"label": "{{user.branch.name|Choose your branch}}", "action": "branches"},
          "hero": {"id": "h", "media": {"type": "image"}, "action": "offers", "secondaryAction": "share"},
          "featured": [{"id": "f", "media": {"type": "image"}, "action": "event/a"}],
          "nav": [{"id": "home", "title": "Home", "action": "top"}, {"id": "orders", "title": "Orders", "action": "orders", "whenHidden": {"id": "help", "title": "Help", "action": "help"}},
            {"id": "shop", "title": "Shop", "action": "shop"}, {"id": "stores", "title": "Stores", "action": "stores"}],
          "bottomBar": {"search": {"hints": ["A store near you", "Shoes"], "hintOpens": ["stores"]}}},
        "sections": [
          {"type": "tile_grid", "id": "all", "tiles": [{"title": "Catalog", "action": "catalog"}, {"title": "Orders", "action": "orders"}]},
          {"type": "slot", "id": "mine", "slot": "mine"}]}"""

    private val mine = object : ScreenSlot {
        override val slot = "mine"
        override val changes: Flow<Unit> = emptyFlow()
        override fun sections(sectionId: String): List<HomeSection> =
            listOf(ShortcutCardsSection(sectionId, items = listOf(ShortcutCardModel("Catalog", action = "catalog"), ShortcutCardModel("Lists", action = "lists"))))
    }
    private val featured = object : ScreenFeatured {
        override val screenId = "home"
        override val changes: Flow<Unit> = emptyFlow()
        override fun current() = listOf("b", "c", "d").map { CampaignHeroModel(id = it, media = MediaModel(), action = "event/$it") }
    }
    private val session = object : SessionRepository { override val currentUser = MutableStateFlow<User?>(User("1", "Ana", "ana@keel.dev")) }
    private val profiles = object : UserProfileRepository {
        override val profile = MutableStateFlow<UserProfile?>(null)
        override fun current() = null
        override suspend fun load(user: User) = error("not used")
        override suspend fun setBranch(branch: BranchRef?) = error("not used")
    }
    private val branch = MutableStateFlow<BranchRef?>(null)
    private val myBranch = object : MyBranchRepository {
        override val selected = branch
        override fun current() = branch.value
        override suspend fun select(branch: BranchRef?) = error("not used")
    }
    private val cache = object : DashboardLayoutCache {
        override fun read(screenId: String): String? = raw
        override fun write(screenId: String, raw: String) = Unit
    }

    private fun home() = DashboardViewModel(
        session, profiles, object : DashboardLayoutSource { override suspend fun fetch(screenId: String) = raw }, emptySet(), emptySet(), cache,
        slots = setOf(mine), featuredSources = setOf(featured), sectionLocks = locks,
    ).apply { load("home") }

    private fun navigation(actions: AppActions = AppActions()) =
        AppNavViewModel(emptySet(), cache, sessionRepository = session, profiles = profiles, myBranch = myBranch, sectionLocks = locks, appActions = actions)

    private val DashboardViewModel.hub get() = state.value.chrome as HubChrome
    private val DashboardViewModel.mine get() = state.value.sections.firstOrNull { it.id == "mine" } as ShortcutCardsSection?
    private val AppNavViewModel.ids get() = state.value.nav.map { it.id }

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun hidingSomethingAlsoRemovesItFromWhatTheAppFillsIn() = runTest {
        val home = home()
        hide("catalog")
        assertEquals(listOf("Lists"), home.mine?.items?.map { it.title })
        assertEquals(listOf("Orders"), (home.state.value.sections.first() as TileGridSection).tiles.map { it.title })
        hide("catalog", "lists")
        assertNull(home.mine)
        // Showing it again brings it back without reopening the screen.
        hide()
        assertEquals(listOf("Catalog", "Lists"), home.mine?.items?.map { it.title })
    }

    @Test
    fun aHiddenFeaturedItemGivesItsPlaceToTheNext() = runTest {
        val home = home()
        assertEquals(listOf("f", "b", "c"), home.hub.featured.map { it.id })
        hide("event/b", "offers")
        assertEquals(listOf("f", "c", "d"), home.hub.featured.map { it.id })
        assertNull(home.hub.hero)
        hide("share")
        assertEquals("offers" to null, home.hub.hero?.let { it.action to it.secondaryAction })
    }

    @Test
    fun ifTheMainButtonIsHiddenTheOtherOneStaysWithItsText() = runTest {
        raw = """{"chrome": {"type": "hub", "hero": {"id": "j", "media": {"type": "image"}, "ctaLabel": "Create", "action": "group/new",
              "secondaryLabel": "I have a code", "secondaryAction": "group/join"}}, "sections": []}"""
        val home = home()
        hide("group/new")
        assertEquals("I have a code" to "group/join", home.hub.hero?.let { it.ctaLabel to it.action })
        assertNull(home.hub.hero?.secondaryLabel)
        hide("group")
        assertNull(home.hub.hero)
    }

    @Test
    fun aHintThatSuggestsSomethingHiddenIsNotShown() = runTest {
        val home = home()
        hide("stores")
        assertEquals(listOf("Shoes"), home.hub.bottomBar.search?.hints)
    }

    @Test
    fun withALockNothingIsRemoved() = runTest {
        val home = home()
        val navigation = navigation()
        val before = home.state.value
        locks.set(mapOf("catalog" to SectionLock("catalog", "Catalog", "Soon"), "shop" to SectionLock("shop", "Shop", "Soon")))
        assertEquals(before.sections, home.state.value.sections)
        assertEquals(before.chrome, home.state.value.chrome)
        assertEquals(listOf("home", "orders", "shop", "stores"), navigation.ids)
    }

    @Test
    fun theNavigationOutsideHomeOffersTheSameDestinations() = runTest {
        val home = home()
        val navigation = navigation()
        hide("shop")
        assertEquals(listOf("home", "orders", "stores"), navigation.ids)
        assertEquals(home.hub.nav.map { it.id }, navigation.ids)
        // Hiding one does not move the others: the app knows each by its place.
        assertEquals(3, navigation.state.value.places["stores"])
        // Another destination takes the place of the one that has a replacement.
        hide("orders")
        assertEquals(listOf("home", "help", "shop", "stores"), navigation.ids)
        assertEquals(home.hub.nav.map { it.id }, navigation.ids)
        assertEquals(1, navigation.state.value.places["help"])
        assertEquals("help", navigation.state.value.destinationOf("help"))
        assertNull(navigation.state.value.destinationOf("orders"))
        hide("orders", "help")
        assertEquals(listOf("home", "shop", "stores"), navigation.ids)
        hide()
        assertEquals(listOf("home", "orders", "shop", "stores"), navigation.ids)
    }

    @Test
    fun theNavigationOnlyOffersWhatThisAppOpens() = runTest {
        assertEquals(listOf("home", "shop"), navigation(AppActions { it == "shop" }).ids)
    }

    @Test
    fun theTitleSaysYourBranchAndFollowsIt() = runTest {
        val navigation = navigation()
        assertEquals("Choose your branch" to "branches", navigation.state.value.let { it.title to it.titleAction })
        branch.value = BranchRef("b-1", "Downtown")
        assertEquals("Downtown", navigation.state.value.title)
        hide("branches")
        assertNull(navigation.state.value.title)
    }
}
