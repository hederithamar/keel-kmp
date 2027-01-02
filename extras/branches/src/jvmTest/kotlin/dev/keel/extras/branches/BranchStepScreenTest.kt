package dev.keel.extras.branches

import dev.keel.foundation.testing.FakeMyBranch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.model.Branch
import dev.keel.foundation.model.Organization
import dev.keel.foundation.navigation.LocalScreenDesigns
import dev.keel.foundation.navigation.ScreenDesigns
import dev.keel.foundation.testing.FakeSession
import kotlin.test.Test
import kotlin.test.assertEquals

/** The step drawn for real: what the person sees and taps. */
@OptIn(ExperimentalTestApi::class)
class BranchStepScreenTest {
    private val mine = FakeMyBranch()
    private val branches = FakeBranches(Directory.of(listOf(Branch("b1", "Downtown"), Branch("b2", "North")), emptyList()))

    @Test
    fun searchesAndPicksTheirBranch() = runComposeUiTest {
        var done = false
        setContent { KeelTheme { BranchStep(branches, mine, FakeSession()).Content(onDone = { done = true }) } }
        waitUntil { onAllNodesWithTag("branch.option").fetchSemanticsNodes().size == 2 }
        onNode(hasSetTextAction()).performTextInput("nor")
        waitUntil { onAllNodesWithTag("branch.option").fetchSemanticsNodes().size == 1 }
        onNodeWithTag("branch.option").performScrollTo().performClick()
        waitUntil { done }
        assertEquals("b2", mine.current()?.id)
    }

    @Test
    fun withoutNetworkItOffersToTryAgain() = runComposeUiTest {
        val found = branches.directory
        branches.directory = null
        setContent { KeelTheme { BranchStep(branches, mine, FakeSession()).Content(onDone = {}) } }
        onNodeWithText(Texts.Common.Errors.network).assertExists()
        branches.directory = found
        onNodeWithTag("branch.retry").performClick()
        waitUntil { onAllNodesWithTag("branch.option").fetchSemanticsNodes().size == 2 }
    }

    /** Drawn by a project, with nothing from the design system: it searches, picks and ends the same. */
    private val own = BranchDesign { state, actions ->
        Column {
            if (state.offline) BasicText("Again", Modifier.clickable(onClick = actions.onRetry))
            if (state.saveFailed) BasicText("Not saved")
            BasicTextField(state.query, actions.onQuery)
            state.organizations.forEach { BasicText("In ${it.name}", Modifier.clickable { actions.onOrganization(it.id) }) }
            state.results.forEach { BasicText("Pick ${it.name}", Modifier.clickable { actions.onPick(it) }) }
        }
    }

    private fun ComposeUiTest.openOwn(onDone: () -> Unit = {}) {
        setContent {
            CompositionLocalProvider(LocalScreenDesigns provides ScreenDesigns(setOf(own))) {
                KeelTheme { BranchStep(branches, mine, FakeSession()).Content(onDone) }
            }
        }
    }

    private fun ComposeUiTest.see(text: String) = waitUntil(text, 5_000L) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun searchesAndPicksWithAProjectsScreen() = runComposeUiTest {
        var done = false
        openOwn { done = true }
        see("Pick Downtown")
        onNodeWithText(Texts.Branches.title).assertDoesNotExist()
        onNode(hasSetTextAction()).performTextInput("nor")
        waitUntil { onAllNodesWithText("Pick Downtown").fetchSemanticsNodes().isEmpty() }
        onNodeWithText("Pick North").performClick()
        waitUntil { done }
        assertEquals("b2", mine.current()?.id)
    }

    @Test
    fun filtersByOrganizationWithAProjectsScreen() = runComposeUiTest {
        branches.directory = Directory.of(listOf(Branch("b1", "Downtown", organization = "acme"), Branch("b2", "North")), listOf(Organization("acme", "Acme")))
        openOwn()
        see("Pick North")
        onNodeWithText("In Acme").performClick()
        waitUntil { onAllNodesWithText("Pick North").fetchSemanticsNodes().isEmpty() }
        onNodeWithText("Pick Downtown").assertExists()
    }

    @Test
    fun aProjectsScreenKnowsWhatFailedAndTriesAgain() = runComposeUiTest {
        val found = branches.directory
        branches.directory = null
        mine.fails = true
        var done = false
        openOwn { done = true }
        see("Again")
        branches.directory = found
        onNodeWithText("Again").performClick()
        see("Pick North")
        onNodeWithText("Pick North").performClick()
        see("Not saved")
        assertEquals(false, done)
        mine.fails = false
        onNodeWithText("Pick North").performClick()
        waitUntil { done }
    }

    @Test
    fun offlineAndEmptyAreNotTheSame() {
        assertEquals(BranchState(), BranchStepState().toBranchState())
        val offline = BranchStepState(loading = false).toBranchState()
        assertEquals(true to false, offline.offline to offline.empty)
        val empty = BranchStepState(loading = false, directory = Directory()).toBranchState()
        assertEquals(false to true, empty.offline to empty.empty)
        assertEquals("North", BranchStepState(loading = false, directory = branches.directory, current = "b2").toBranchState().current?.name)
    }
}
