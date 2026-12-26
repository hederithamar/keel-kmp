package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.model.HubNavItemModel
import dev.keel.foundation.designsystem.model.ShortcutCardModel
import dev.keel.foundation.designsystem.model.TileModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.model.SectionLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The covers' bar (KeelHubTopBar and KeelHubMorphBar) is used by every home: without a title it paints
 * nothing on the left; with a title it shows it, and it is only tappable ("⌄") if it opens something.
 */
@OptIn(ExperimentalTestApi::class)
class KeelHubBarUiTest {
    private val changes = SemanticsMatcher("changes") {
        it.config.getOrNull(SemanticsActions.OnClick)?.label == Texts.Design.change
    }

    @Test
    fun withATitleItShowsItAndItIsTappable() = runComposeUiTest {
        setContent { KeelTheme { KeelHubTopBar(title = "Centro", userName = "Ana", onTitleClick = {}, onProfileClick = {}) } }
        onNodeWithText("Centro").assertExists()
        assertEquals(1, onAllNodes(changes).fetchSemanticsNodes().size)
    }

    @Test
    fun withoutATitleItPaintsNothingOnTheLeft() = runComposeUiTest {
        setContent {
            KeelTheme {
                KeelHubTopBar(title = null, userName = "Ana", onTitleClick = {}, onProfileClick = {})
                KeelHubMorphBar(
                    title = null,
                    items = listOf(HubNavItemModel(id = "a", title = "Uno"), HubNavItemModel(id = "b", title = "Dos")),
                    selectedId = "a",
                    userName = "Ana",
                    onTitleClick = {},
                    onSelect = {},
                    onProfileClick = {},
                    progress = { 0f },
                )
            }
        }
        assertEquals(0, onAllNodes(changes).fetchSemanticsNodes().size)
        onNodeWithText("Uno").assertExists()
    }

    @Test
    fun withoutAnActionTheTitleIsOnlyRead() = runComposeUiTest {
        setContent { KeelTheme { KeelHubTopBar(title = "Centro", userName = "Ana", onTitleClick = null, onProfileClick = {}) } }
        onNodeWithText("Centro").assertExists()
        assertEquals(0, onAllNodes(changes).fetchSemanticsNodes().size)
    }

    private val locks = MutableStateFlow(emptyMap<String, SectionLock>())
    private fun lock(key: String, hidden: Boolean = false) = mapOf(key to SectionLock(key, key, "Soon", hidden))

    @Composable
    private fun WithLocks(content: @Composable () -> Unit) = CompositionLocalProvider(LocalSectionLocks provides locks) { KeelTheme { content() } }

    /** Does what [tag] draws change when [key] is locked, and come back when it is not? */
    private fun showsTheLock(tag: String, key: String, content: @Composable () -> Unit) = runComposeUiTest {
        fun pixels() = onNodeWithTag(tag).captureToImage().toPixelMap().buffer
        locks.value = emptyMap()
        setContent { WithLocks(content) }
        val open = pixels()
        locks.value = lock(key)
        waitForIdle()
        assertFalse(open.contentEquals(pixels()), "$tag looks the same with its lock")
        onNodeWithTag(tag).assertExists()
        locks.value = lock("another")
        waitForIdle()
        assertTrue(open.contentEquals(pixels()), "$tag changed with another section's lock")
    }

    private val destinations = listOf(
        HubNavItemModel(id = "a", title = "Uno", icon = "home", action = "top"),
        HubNavItemModel(id = "b", title = "Dos", icon = "bookmark", action = "shop"),
        HubNavItemModel(id = "c", title = "Tres", icon = "bookmark", action = "games", dock = true),
    )

    @Composable
    private fun Morph(progress: Float) = KeelHubMorphBar(
        title = null, items = destinations, selectedId = "a", userName = "Ana", onTitleClick = null, onSelect = {}, onProfileClick = {}, progress = { progress },
    )

    @Test
    fun aLockedDestinationShowsItInEveryNavigation() {
        showsTheLock("nav.b", "shop") { Morph(0f) }
        showsTheLock("nav.c", "games") { Morph(0f) }
        showsTheLock("nav.c", "games") { Morph(1f) }
        listOf(false, true).forEach { extended ->
            showsTheLock("nav.b", "shop") { KeelSideNav(destinations, "a", "Ana", onSelect = {}, onProfileClick = {}, extended = extended) }
        }
    }

    /** The lock, whole and inside or on the corner of its destination: [boundsInRoot] is what is left of it after every clip. */
    private fun wholeLocks(expected: Int, locked: Map<String, SectionLock>, content: @Composable () -> Unit) = runComposeUiTest {
        locks.value = locked
        setContent { WithLocks { Box(Modifier.width(402.dp).padding(top = 20.dp)) { content() } } }
        val badges = onAllNodesWithTag("lock.badge", useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals(expected, badges.size)
        badges.forEach { assertEquals(it.size.toSize(), it.boundsInRoot.size, "the lock is cut off") }
    }

    @Test
    fun theLockIsSeenWholeInTheBarAndOnTilesAndCards() {
        listOf(0f, 0.5f, 1f).forEach { p -> wholeLocks(2, lock("shop") + lock("games")) { Morph(p) } }
        wholeLocks(1, lock("shop")) { KeelTileApps(listOf(TileModel(title = "Dos", icon = "bookmark", action = "shop")), onAction = {}) }
        wholeLocks(1, lock("shop")) { KeelShortcutCards(listOf(ShortcutCardModel(title = "Dos", icon = "bookmark", action = "shop")), onAction = {}) }
    }

    @Test
    fun withFiveDestinationsTheLockDoesNotShortenTheName() = listOf(0f, 1f).forEach { p ->
        runComposeUiTest {
            locks.value = lock("catalog")
            val items = listOf("Home", "Shop", "Help", "Catalog").map { HubNavItemModel(id = it, title = it, action = it.lowercase()) } +
                HubNavItemModel(id = "club", title = "Club", icon = "bookmark", action = "club", dock = true)
            setContent {
                WithLocks {
                    Box(Modifier.width(402.dp)) {
                        KeelHubMorphBar(null, items, "Home", "Ana", onTitleClick = null, onSelect = {}, onProfileClick = {}, progress = { p })
                    }
                }
            }
            val texts = mutableListOf<TextLayoutResult>()
            onNodeWithText("Catalog", useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(texts)
            assertFalse(texts.single().isLineEllipsized(0), "the name is cut off at $p")
            // And the lock covers no letters: it ends above the line's x-height.
            val name = onNodeWithText("Catalog", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val badge = onNodeWithTag("lock.badge", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertTrue(badge.bottom <= name.top + name.height / 4, "the lock covers the name at $p")
        }
    }

    @Test
    fun withTheNoticesHiddenThereIsNoBell() = listOf<@Composable () -> Unit>(
        { KeelHubTopBar(title = null, userName = "Ana", onTitleClick = null, onProfileClick = {}, onInboxClick = {}, inboxKey = "notices") },
        {
            KeelHubMorphBar(
                title = null, items = destinations, selectedId = "a", userName = "Ana", onTitleClick = null, onSelect = {}, onProfileClick = {},
                progress = { 0f }, onInboxClick = {}, inboxKey = "notices",
            )
        },
    ).forEach { bar ->
        runComposeUiTest {
            locks.value = lock("notices")
            setContent { WithLocks(bar) }
            onNodeWithContentDescription(Texts.Design.notices).assertExists()
            locks.value = lock("notices", hidden = true)
            waitForIdle()
            onNodeWithContentDescription(Texts.Design.notices).assertDoesNotExist()
        }
    }
}
