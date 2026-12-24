package dev.keel.foundation.dashboard

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.CompositionLocalProvider
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.domain.SectionLocks
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.UserProfileRepository
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.model.SectionLock
import dev.keel.foundation.model.User
import dev.keel.foundation.model.UserProfile
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/** Home's bar on a screen of a feature's own: the same destinations, and where each tap leads. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class HubNavHeaderUiTest {
    private val locks = SectionLocks()
    private val layout = """{"chrome": {"type": "hub", "location": {"label": "Downtown", "action": "branches"}, "nav": [
        {"id": "home", "title": "Home", "action": "top"}, {"id": "shop", "title": "Shop", "action": "shop"}, {"id": "help", "title": "Help", "action": "help"}]}}"""

    private val navigation by lazy {
        AppNavViewModel(
            definitions = setOf(DashboardDefinition(screenId = "home", fallback = layout)),
            cache = object : DashboardLayoutCache {
                override fun read(screenId: String): String? = null
                override fun write(screenId: String, raw: String) = Unit
            },
            sessionRepository = object : SessionRepository { override val currentUser = MutableStateFlow<User?>(User("1", "Ana", "ana@keel.dev")) },
            profiles = object : UserProfileRepository {
                override val profile = MutableStateFlow<UserProfile?>(null)
                override fun current() = null
                override suspend fun load(user: User) = error("not used")
                override suspend fun setBranch(branch: BranchRef?) = error("not used")
            },
            sectionLocks = locks,
        )
    }

    private val shown = object : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
    }

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun eachTapLeadsWhereItDoesFromHomeAndWhatIsHiddenIsNotThere() = runComposeUiTest {
        val opened = mutableListOf<String>()
        setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides shown) {
                KeelTheme { HubNavHeader(selected = "shop", onAction = opened::add, onSelect = { opened += "back to top" }, compact = { 0f }, viewModel = navigation) }
            }
        }
        listOf("nav.home", "nav.shop", "nav.help").forEach { onNodeWithTag(it).performClick() }
        onNodeWithText("Downtown").performClick()
        assertEquals(listOf("home", "back to top", "help", "branches"), opened)

        locks.set(mapOf("help" to SectionLock("help", "Help", "", hidden = true)))
        waitForIdle()
        onNodeWithTag("nav.help").assertDoesNotExist()
        // A navigation with a single destination leads nowhere: only the title, the bell and your avatar are left.
        locks.set(listOf("help", "home", "top").associateWith { SectionLock(it, it, "", hidden = true) })
        waitForIdle()
        onNodeWithTag("nav.shop").assertDoesNotExist()
        onNodeWithText("Downtown").assertExists()
    }
}
