package dev.keel.feature.startup.impl

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import dev.keel.feature.startup.api.StartupDesign
import dev.keel.feature.startup.api.StartupState
import dev.keel.feature.startup.impl.presentation.StartupViewModel
import dev.keel.feature.startup.impl.ui.StartupScreen
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.navigation.LocalScreenDesigns
import dev.keel.foundation.navigation.ScreenDesign
import dev.keel.foundation.navigation.ScreenDesigns
import dev.keel.foundation.startup.InitContext
import dev.keel.foundation.startup.InitPhase
import dev.keel.foundation.startup.Initializer
import dev.keel.foundation.startup.StartupRunner
import dev.keel.foundation.testing.FakeSession
import kotlin.test.Test
import kotlin.test.assertTrue

/** Startup says the same and retries the same with the base's splash and with a project's. */
@OptIn(ExperimentalTestApi::class)
class StartupDesignTest {
    private var failuresLeft = 1
    private val states = mutableListOf<StartupState>()
    private var finished: Boolean? = null

    private val server = object : Initializer {
        override val id = "server"
        override val phase = InitPhase.AppLaunch
        override val critical = true
        override val label = "Server"
        override suspend fun initialize(context: InitContext) {
            if (failuresLeft-- > 0) error("down")
        }
    }

    private val own = StartupDesign { state, actions ->
        states += state
        Column {
            BasicText(state.message)
            actions.onRetry?.let { BasicText("Again", Modifier.clickable(onClick = it)) }
        }
    }

    private fun ComposeUiTest.open(vararg designs: ScreenDesign) {
        val viewModel = StartupViewModel(StartupRunner(setOf(server)), FakeSession(user = null))
        setContent {
            CompositionLocalProvider(LocalScreenDesigns provides ScreenDesigns(designs.toSet())) {
                KeelTheme { StartupScreen(onFinish = { finished = it }, viewModel = viewModel) }
            }
        }
    }

    @Test
    fun retriesFromTheBasesSplash() = runComposeUiTest {
        open()
        onNodeWithText(Texts.Common.retry).performClick()
        waitUntil { finished == false }
    }

    @Test
    fun retriesFromAProjectsSplash() = runComposeUiTest {
        open(own)
        onNodeWithText(Texts.Startup.failed(what = "Server")).assertExists()
        assertTrue(states.last().failed)
        onNodeWithText("Again").performClick()
        waitUntil { finished == false }
        onNodeWithText("Again").assertDoesNotExist()
    }
}
