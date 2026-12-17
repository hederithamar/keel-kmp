package dev.keel.feature.startup.impl

import app.cash.turbine.test
import dev.keel.foundation.startup.InitContext
import dev.keel.foundation.startup.InitPhase
import dev.keel.foundation.startup.Initializer
import dev.keel.foundation.startup.StartupRunner
import dev.keel.foundation.testing.FakeSession
import dev.keel.feature.startup.impl.presentation.StartupEffect
import dev.keel.feature.startup.impl.presentation.StartupIntent
import dev.keel.feature.startup.impl.presentation.StartupViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The startup flows: no session, with a session, and when something indispensable fails. */
@OptIn(ExperimentalCoroutinesApi::class)
class StartupViewModelTest {
    private val ran = mutableListOf<String>()

    private inner class Init(
        override val id: String,
        override val phase: InitPhase,
        override val critical: Boolean = false,
        var failuresLeft: Int = 0,
    ) : Initializer {
        override val label = "Preparando $id"

        override suspend fun initialize(context: InitContext) {
            if (failuresLeft > 0) {
                failuresLeft--
                error("$id failed")
            }
            ran += id
        }
    }

    private fun TestScope.viewModel(session: FakeSession, vararg inits: Initializer): StartupViewModel {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        return StartupViewModel(StartupRunner(inits.toSet(), dispatcher), session)
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun withoutASessionItOnlyRunsTheLaunchAndSendsToTheEntrance() = runTest {
        val viewModel = viewModel(FakeSession(user = null), Init("config", InitPhase.AppLaunch), Init("perfil", InitPhase.PostAuth))
        viewModel.effects.test { assertEquals(StartupEffect.Finished(loggedIn = false), awaitItem()) }
        assertEquals(listOf("config"), ran)
    }

    @Test
    fun withASessionItAlsoPreparesWhatBelongsToThePerson() = runTest {
        val viewModel = viewModel(FakeSession(), Init("config", InitPhase.AppLaunch), Init("perfil", InitPhase.PostAuth))
        viewModel.effects.test { assertEquals(StartupEffect.Finished(loggedIn = true), awaitItem()) }
        assertEquals(listOf("config", "perfil"), ran)
        assertEquals(InitPhase.PostAuth, viewModel.state.value.phase)
    }

    @Test
    fun ifSomethingEssentialFailsItSaysWhatAndRetryingOnlyRepeatsThat() = runTest {
        val broken = Init("servidor", InitPhase.AppLaunch, critical = true, failuresLeft = 1)
        val viewModel = viewModel(FakeSession(user = null), Init("config", InitPhase.AppLaunch), broken)
        assertEquals(listOf("Preparando servidor"), viewModel.state.value.failed)

        viewModel.onIntent(StartupIntent.Retry)
        viewModel.effects.test { assertEquals(StartupEffect.Finished(loggedIn = false), awaitItem()) }
        assertNull(viewModel.state.value.failed)
        // "config" had already finished: it is not repeated.
        assertEquals(listOf("config", "servidor"), ran)
    }

    @Test
    fun somethingOptionalThatFailsDoesNotStopTheApp() = runTest {
        val viewModel = viewModel(FakeSession(user = null), Init("extras", InitPhase.AppLaunch, failuresLeft = 1))
        viewModel.effects.test { assertEquals(StartupEffect.Finished(loggedIn = false), awaitItem()) }
        assertNull(viewModel.state.value.failed)
    }
}
