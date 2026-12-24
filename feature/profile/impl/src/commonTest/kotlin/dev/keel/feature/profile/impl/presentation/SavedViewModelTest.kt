package dev.keel.feature.profile.impl.presentation

import dev.keel.foundation.domain.SavedRepository
import dev.keel.foundation.domain.SectionLocks
import dev.keel.foundation.model.SavedItem
import dev.keel.foundation.model.SectionLock
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class SavedViewModelTest {
    private val saved = object : SavedRepository {
        override val items = MutableStateFlow(listOf("screen/a", "screen/b").map { SavedItem(it, SavedItem.SCREEN, it, action = it, savedAt = 0) })
        override suspend fun toggle(item: SavedItem) = error("not used")
        override suspend fun remove(id: String) = error("not used")
    }

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun whatIsHiddenIsNotListedButStaysSaved() = runTest(UnconfinedTestDispatcher()) {
        val locks = SectionLocks()
        val viewModel = SavedViewModel(saved, locks)
        backgroundScope.launch { viewModel.items.collect {} }
        locks.set(mapOf("screen/a" to SectionLock("screen/a", "A", "", hidden = true)))
        assertEquals(listOf("screen/b"), viewModel.items.value.map { it.id })
        locks.set(mapOf("screen/a" to SectionLock("screen/a", "A", "Soon")))
        assertEquals(listOf("screen/a", "screen/b"), viewModel.items.value.map { it.id })
    }
}
