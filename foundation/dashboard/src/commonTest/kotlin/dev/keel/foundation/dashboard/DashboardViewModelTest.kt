package dev.keel.foundation.dashboard

import dev.keel.foundation.model.ActionUri
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.UserProfileRepository
import dev.keel.foundation.model.Address
import dev.keel.foundation.model.UserProfile
import dev.keel.foundation.navigation.FeatureEntry
import dev.keel.foundation.model.User
import dev.keel.foundation.sdui.home.InfoRowSection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val session = object : SessionRepository {
        override val currentUser: StateFlow<User?> = MutableStateFlow(User("1", "Ana López", "ana@keel.dev"))
    }
    private val bundled = DashboardDefinition(
        screenId = "market",
        fallback = """{"chrome":{"type":"simple","title":"Empaquetado"},
            "sections":[{"type":"info_row","id":"local","row":{"title":"Hola {{user.firstName}}"}}]}""",
    )

    private val profileFlow = MutableStateFlow<UserProfile?>(null)
    private val profiles = object : UserProfileRepository {
        override val profile = profileFlow
        override fun current() = profileFlow.value
        override suspend fun load(user: User) = error("not used")
        override suspend fun setBranch(branch: dev.keel.foundation.model.BranchRef?) = error("not used")
    }

    private val cache = object : DashboardLayoutCache {
        val values = mutableMapOf<String, String>()
        override fun read(screenId: String) = values[screenId]
        override fun write(screenId: String, raw: String) { values[screenId] = raw }
    }

    private class FakeSource(var response: () -> String) : DashboardLayoutSource {
        var calls = 0
        override suspend fun fetch(screenId: String): String {
            calls++
            return response()
        }
    }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun serverLayoutWins() = runTest {
        val source = FakeSource { """{"chrome":{"type":"simple","title":"Servidor"},"sections":[{"type":"info_row","id":"remote","row":{"title":"x"}}]}""" }
        val viewModel = DashboardViewModel(session, profiles, source, setOf(bundled), emptySet(), cache)

        viewModel.load("market")

        val state = viewModel.state.value
        assertEquals("Servidor", (state.chrome as SimpleChrome).title)
        assertEquals(listOf("remote"), state.sections.map { it.id })
        assertFalse(state.isLoading)
    }

    @Test
    fun theBranchNameShowsAndWithoutOneTheDefault() = runTest {
        val layout = """{"chrome":{"type":"simple","title":"{{user.branch.name|Elige tu sucursal}} · {{user.branch.organization|}}"},"sections":[]}"""
        fun branch(ref: dev.keel.foundation.model.BranchRef?) = object : dev.keel.foundation.domain.MyBranchRepository {
            override val selected = MutableStateFlow(ref)
            override fun current() = ref
            override suspend fun select(branch: dev.keel.foundation.model.BranchRef?) = error("not used")
        }
        val with = DashboardViewModel(session, profiles, FakeSource { layout }, setOf(bundled), emptySet(), cache,
            myBranch = branch(dev.keel.foundation.model.BranchRef("b-1", "Centro", "Norte")))
        with.load("market")
        assertEquals("Centro · Norte", (with.state.value.chrome as SimpleChrome).title)
        val without = DashboardViewModel(session, profiles, FakeSource { layout }, setOf(bundled), emptySet(), cache, myBranch = branch(null))
        without.load("market")
        assertEquals("Elige tu sucursal · ", (without.state.value.chrome as SimpleChrome).title)
    }

    @Test
    fun theBellSurvivesLoadingAScreen() = runTest {
        val inbox = object : Inbox {
            override val action = "notices"
            override val unread = kotlinx.coroutines.flow.MutableStateFlow(2)
        }
        val source = FakeSource { "{}" }
        val viewModel = DashboardViewModel(session, profiles, source, setOf(bundled), emptySet(), cache, inboxes = setOf(inbox))

        viewModel.load("market")

        assertEquals("notices" to 2, viewModel.state.value.inbox)
    }

    @Test
    fun bundledChromeIsAvailableBeforeTheServerAnswers() = runTest {
        val source = FakeSource { error("should not matter") }
        val viewModel = DashboardViewModel(session, profiles, source, setOf(bundled), emptySet(), cache)
        Dispatchers.setMain(kotlinx.coroutines.test.StandardTestDispatcher(testScheduler))

        viewModel.load("market")

        assertEquals("Empaquetado", (viewModel.state.value.chrome as SimpleChrome).title)
        assertTrue(viewModel.state.value.isLoading)
        assertEquals(0, source.calls)
    }

    @Test
    fun serverFailureFallsBackToBundledLayout() = runTest {
        val viewModel = DashboardViewModel(session, profiles, FakeSource { error("sin red") }, setOf(bundled), emptySet(), cache)

        viewModel.load("market")

        val state = viewModel.state.value
        assertEquals("Empaquetado", (state.chrome as SimpleChrome).title)
        assertEquals("Hola Ana", (state.sections.single() as InfoRowSection).row.title)
        assertFalse(state.failed)
    }

    @Test
    fun withoutServerNorBundledLayoutItFailsAndRetries() = runTest {
        val source = FakeSource { error("sin red") }
        val viewModel = DashboardViewModel(session, profiles, source, emptySet(), emptySet(), cache)

        viewModel.load("wallet")
        assertTrue(viewModel.state.value.failed)

        source.response = { """{"sections":[]}""" }
        viewModel.refresh()
        assertFalse(viewModel.state.value.failed)
        assertEquals(2, source.calls)
    }

    @Test
    fun loadIsIdempotentAndTabSelectionIsKept() = runTest {
        val source = FakeSource { "{}" }
        val viewModel = DashboardViewModel(session, profiles, source, emptySet(), emptySet(), cache)

        viewModel.load("market")
        viewModel.selectTab("aisles", "dairy")
        viewModel.load("market")

        assertEquals(1, source.calls)
        assertEquals(mapOf("aisles" to "dairy"), viewModel.state.value.selectedTabs)
    }

    @Test
    fun hubVerticalsAreCrossedWithTheInstalledOnes() = runTest {
        val hub = DashboardDefinition(
            screenId = "home",
            fallback = """{"chrome":{"type":"hub","verticals":[
                {"id":"market","title":"Mercado","action":"vertical/market"},
                {"id":"pharmacy","title":"Farmacia","action":"vertical/pharmacy"}]}}""",
        )
        val installed = setOf(
            FeatureEntry(id = "food", title = "Restaurantes", description = "", emoji = "🍔", route = TestRoute("food"), order = 1),
            FeatureEntry(id = "market", title = "Mercado", description = "", emoji = "🛒", route = TestRoute("market"), order = 0),
        )
        val viewModel = DashboardViewModel(session, profiles, FakeSource { error("sin red") }, setOf(hub), installed, cache)

        viewModel.load("home")

        val verticals = (viewModel.state.value.chrome as HubChrome).verticals
        assertEquals(listOf("market", "pharmacy", "food"), verticals.map { it.id })
        assertEquals(listOf(true, false, true), verticals.map { it.enabled })
        assertEquals(ActionUri.vertical("food"), verticals.last().action)
        assertEquals(TestRoute("market"), viewModel.routeFor("market"))
        assertEquals(null, viewModel.routeFor("pharmacy"))
    }

    @Test
    fun placeholderComesFromTheBundledSections() = runTest {
        val viewModel = DashboardViewModel(session, profiles, FakeSource { "{}" }, setOf(bundled), emptySet(), cache)
        Dispatchers.setMain(kotlinx.coroutines.test.StandardTestDispatcher(testScheduler))

        viewModel.load("market")

        assertEquals(listOf("local"), viewModel.state.value.placeholder.map { it.id })
        assertTrue(viewModel.state.value.showSkeletons)
    }

    @Test
    fun goodServerLayoutIsCachedRawAndUsedWhenTheServerFails() = runTest {
        val remote = """{"chrome":{"type":"simple","title":"Hola {{user.firstName}}"}}"""
        val source = FakeSource { remote }
        DashboardViewModel(session, profiles, source, setOf(bundled), emptySet(), cache).load("market")
        assertEquals(remote, cache.values["market"])

        source.response = { error("sin red") }
        val offline = DashboardViewModel(session, profiles, source, setOf(bundled), emptySet(), cache)
        offline.load("market")
        assertEquals("Hola Ana", (offline.state.value.chrome as SimpleChrome).title)
    }

    @Test
    fun brokenServerLayoutIsNotCached() = runTest {
        DashboardViewModel(session, profiles, FakeSource { """{"schemaVersion":99}""" }, setOf(bundled), emptySet(), cache).load("market")
        assertEquals(null, cache.values["market"])
    }

    @Test
    fun variablesComeFromTheProfileAndReResolveWhenItChanges() = runTest {
        val hub = DashboardDefinition(
            screenId = "home",
            fallback = """{"chrome":{"type":"hub","location":{"label":"{{user.address.label|Tu dirección}}","address":"x"}},
                "sections":[{"type":"info_row","id":"hi","row":{"title":"Hola {{user.firstName}}"}}]}""",
        )
        val viewModel = DashboardViewModel(session, profiles, FakeSource { error("sin red") }, setOf(hub), emptySet(), cache)
        viewModel.load("home")
        assertEquals("Tu dirección", (viewModel.state.value.chrome as HubChrome).location?.label)
        assertEquals("Hola Ana", (viewModel.state.value.sections.single() as InfoRowSection).row.title)

        profileFlow.value = UserProfile("1", "Anita López", "ana@keel.dev", Address("Casa", "Reforma 123"))

        assertEquals("Casa", (viewModel.state.value.chrome as HubChrome).location?.label)
        assertEquals("Hola Anita", (viewModel.state.value.sections.single() as InfoRowSection).row.title)
    }
}

/** An installed vertical's route, for the tests. */
private data class TestRoute(val id: String) : androidx.navigation3.runtime.NavKey
