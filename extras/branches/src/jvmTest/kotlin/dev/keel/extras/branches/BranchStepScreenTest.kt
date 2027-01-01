package dev.keel.extras.branches

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.model.Branch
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
}
