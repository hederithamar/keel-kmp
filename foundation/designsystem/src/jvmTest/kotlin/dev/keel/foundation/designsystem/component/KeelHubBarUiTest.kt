package dev.keel.foundation.designsystem.component

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.model.HubNavItemModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
