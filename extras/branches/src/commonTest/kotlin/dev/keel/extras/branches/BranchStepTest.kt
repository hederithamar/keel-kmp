package dev.keel.extras.branches

import dev.keel.foundation.testing.FakeMyBranch
import dev.keel.foundation.common.Texts
import dev.keel.foundation.model.Branch
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.testing.FakeSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class BranchStepTest {
    private val directory = Directory.of(listOf(Branch("b1", "Downtown"), Branch("b2", "North")), emptyList())
    private val mine = FakeMyBranch()
    private val branches = FakeBranches(directory)

    private fun step(from: Branches = branches) = BranchStep(from, mine, FakeSession())

    private fun TestScope.chooser() = BranchChooser(branches, mine, TestScope(UnconfinedTestDispatcher(testScheduler))).also { it.load() }

    @Test
    fun isAskedOnceAndOnlyWithSomethingToChoose() = runTest {
        assertFalse(step().isDone(emptySet()))
        assertTrue(step().isDone(setOf("branch")), "skipped: it is not asked again")
        branches.directory = Directory()
        assertTrue(step().isDone(emptySet()), "no branches")
        branches.directory = null
        assertTrue(step().isDone(emptySet()), "it could not be read")
        branches.directory = directory
        mine.select(BranchRef("b1", "Downtown"))
        assertTrue(step().isDone(emptySet()), "already chosen")
    }

    @Test
    fun aServerThatDoesNotAnswerDoesNotHoldTheEntry() = runTest {
        val silent = object : Branches {
            override suspend fun load(): Directory? = awaitCancellation()
            override fun known(): Directory? = null
        }
        assertTrue(step(silent).isDone(emptySet()))
    }

    @Test
    fun pickingSavesTheBranchAndEnds() = runTest {
        val chooser = chooser()
        var done = 0
        chooser.pick("b2") { done++ }
        assertEquals(BranchRef("b2", "North", null), mine.current())
        assertEquals(1, done)
        assertEquals(Texts.Branches.yours to "North", step().summary())
    }

    @Test
    fun ifItIsNotSavedItSaysSoAndStays() = runTest {
        mine.fails = true
        val chooser = chooser()
        var done = 0
        chooser.pick("b2") { done++ }
        assertTrue(chooser.state.value.saveFailed)
        assertFalse(chooser.state.value.saving)
        assertEquals(0, done)
        mine.fails = false
        chooser.pick("b2") { done++ }
        assertFalse(chooser.state.value.saveFailed)
        assertEquals(1, done)
    }

    @Test
    fun tryingAgainAfterBeingOfflineBringsTheBranches() = runTest {
        branches.directory = null
        val chooser = chooser()
        assertNull(chooser.state.value.directory)
        branches.directory = directory
        chooser.load()
        assertEquals(listOf("b1", "b2"), chooser.state.value.results.map { it.id })
    }

    @Test
    fun aLongDirectoryShowsTheFirstOnesAndSaysThereAreMore() = runTest {
        branches.directory = Directory.of((10..40).map { Branch("b$it", "Branch $it") }, emptyList())
        val chooser = chooser()
        assertEquals(BranchStepState.SHOWN, chooser.state.value.results.size)
        assertTrue(chooser.state.value.more)
        chooser.search("40")
        assertEquals(listOf("b40"), chooser.state.value.results.map { it.id })
        assertFalse(chooser.state.value.more)
    }

    @Test
    fun profileShowsWhatIsChosenAndHidesTheRowWithNoBranches() = runTest {
        assertEquals(false, step().profileShortcut()?.chosen)
        branches.directory = Directory()
        assertNull(step().profileShortcut())
        mine.select(BranchRef("b1", "Downtown"))
        assertEquals("Downtown", step().profileShortcut()?.value)
    }
}
