package dev.keel.feature.access.impl

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.lifecycle.ViewModel
import dev.keel.feature.access.api.AccessCodeDesign
import dev.keel.feature.access.api.ChosenLine
import dev.keel.feature.access.api.OnboardingDesign
import dev.keel.feature.access.api.OnboardingState
import dev.keel.feature.access.api.VerifyEmailDesign
import dev.keel.feature.access.api.VerifyToPublishDesign
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.domain.AccessRepository
import dev.keel.foundation.domain.AccessStatus
import dev.keel.foundation.domain.AuthRepository
import dev.keel.foundation.model.UserProfile
import dev.keel.foundation.navigation.LocalScreenDesigns
import dev.keel.foundation.navigation.ScreenDesign
import dev.keel.foundation.navigation.ScreenDesigns
import dev.keel.foundation.onboarding.LocalStepFullScreen
import dev.keel.foundation.onboarding.OnboardingStep
import dev.keel.foundation.onboarding.StepControls
import dev.keel.foundation.onboarding.tips.HomeTip
import dev.keel.foundation.onboarding.tips.Tips
import dev.keel.foundation.onboarding.tips.WhatsNewItem
import dev.keel.foundation.testing.FakeAuth
import dev.keel.foundation.testing.FakeProfiles
import dev.keel.foundation.testing.FakeSession
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Onboarding works the same when a project draws what goes around the steps, the code or "Confirm your email". */
@OptIn(ExperimentalTestApi::class)
class AccessDesignsTest {
    private object NoTips : Tips {
        override suspend fun forHome(returning: Boolean): HomeTip? = null
        override fun startTour() = Unit
        override suspend fun tourFinished(skipped: Boolean, shown: Int) = Unit
        override fun newsClosed(id: String, opened: Boolean) = Unit
        override suspend fun whatsNew(): List<WhatsNewItem> = emptyList()
        override fun markSeen(ids: Collection<String>) = Unit
    }

    private class Step(override val id: String, override val order: Int, override val required: Boolean, val draw: @Composable (() -> Unit) -> Unit) : OnboardingStep {
        override suspend fun isDone(seen: Set<String>) = id in seen

        @Composable
        override fun Content(onDone: () -> Unit) = draw(onDone)
    }

    private val access = object : AccessRepository {
        var status = AccessStatus.Granted
        override suspend fun status() = status
        override suspend fun redeem(code: String): Outcome<Unit> {
            status = AccessStatus.Granted
            return Outcome.Success(Unit)
        }
    }
    private val auth = FakeAuth()

    /** The email is still unconfirmed, also when asking the server again. */
    private val unconfirmed = object : AuthRepository by auth {
        override fun isEmailVerified() = false
        override suspend fun refreshEmailVerified(): Outcome<Boolean> = Outcome.Success(false)
    }
    private var entered = 0
    private var controls: StepControls? = null

    /** The step goes in two different places, depending on whether it asked for the whole window. */
    private val frame = object : OnboardingDesign {
        @Composable
        override fun Content(state: OnboardingState, controls: StepControls, step: @Composable (Modifier) -> Unit) {
            this@AccessDesignsTest.controls = controls
            if (state.fullScreen) {
                Box { step(Modifier) }
            } else {
                Column {
                    BasicText("${controls.index + 1} of ${controls.total}")
                    controls.onSkip?.let { BasicText("Later", Modifier.clickable(onClick = it)) }
                    step(Modifier)
                }
            }
        }
    }

    private fun ComposeUiTest.open(steps: List<OnboardingStep>, requireCode: Boolean = false, vararg designs: ScreenDesign) {
        val profiles = FakeProfiles(UserProfile(uid = "ana", name = "Ana", email = "ana@keel.test"))
        val viewModel = OnboardingViewModel(steps.toSet(), profiles, access, auth, FakeSession(), NoTips, requireCode = requireCode)
        setContent {
            CompositionLocalProvider(LocalScreenDesigns provides ScreenDesigns(designs.toSet())) {
                KeelTheme { OnboardingScreen(editing = false, onFinish = { entered++ }, viewModel = viewModel) }
            }
        }
    }

    private fun done(id: String, order: Int, required: Boolean = true) = Step(id, order, required) { onDone -> BasicText("Done with $id", Modifier.clickable(onClick = onDone)) }

    @Test
    fun aProjectsFrameTakesThePersonThroughTheSteps() = runComposeUiTest {
        open(listOf(done("one", 1), done("two", 2)), designs = arrayOf(frame))
        waitUntil { controls?.total == 2 }
        onNodeWithText("1 of 2").assertExists()
        assertNull(controls?.onBack)
        assertNull(controls?.onSkip)
        onNodeWithText("Done with one").performClick()
        waitUntil { controls?.index == 1 }
        assertNotNull(controls?.onBack)
        waitForIdle()
        onNodeWithText("Done with two").performClick()
        waitUntil { entered == 1 }
    }

    /** If the step were started over when its place changes, asking for the whole window would never end. */
    @Test
    fun aStepKeepsWhatItHadWhenItTakesTheWholeWindow() = runComposeUiTest {
        var starts = 0
        val step = Step("one", 1, required = true) {
            val fullScreen = LocalStepFullScreen.current
            var taps by remember { mutableStateOf(0) }
            DisposableEffect(Unit) {
                starts++
                onDispose { }
            }
            BasicText("Taps $taps", Modifier.clickable { taps++; fullScreen(taps % 2 == 1) })
        }
        open(listOf(step), designs = arrayOf(frame))
        waitUntil { controls != null }
        onNodeWithText("Taps 0").performClick()
        waitForIdle()
        onNodeWithText("1 of 1").assertDoesNotExist()
        onNodeWithText("Taps 1").performClick()
        waitForIdle()
        onNodeWithText("1 of 1").assertExists()
        onNodeWithText("Taps 2").assertExists()
        assertEquals(1, starts)
    }

    @Test
    fun theWayOutDependsOnTheStepAndOnWhereItWasOpenedFrom() {
        fun controls(required: Boolean, index: Int = 0, editing: Boolean = false) =
            OnboardingUiState(steps = listOf(done("one", 1, required), done("two", 2, required)), index = index).controls(editing, {}, {}, {})
        assertNull(controls(required = true).onSkip)
        assertNotNull(controls(required = false).onSkip)
        assertNotNull(controls(required = true, index = 1).onBack)
        val fromProfile = controls(required = false, editing = true)
        assertNull(fromProfile.onSkip)
        assertNotNull(fromProfile.onClose)
    }

    @Test
    fun aProjectsScreenAsksForTheCode() = runComposeUiTest {
        access.status = AccessStatus.NeedsCode
        val code = AccessCodeDesign { state, actions ->
            Column {
                BasicTextField(state.code, actions.onCode, Modifier.testTag("code"))
                if (state.complete) BasicText("Use it", Modifier.clickable(onClick = actions.onSubmit))
            }
        }
        open(emptyList(), requireCode = true, designs = arrayOf(code))
        onNodeWithText("Use it").assertDoesNotExist()
        onNodeWithTag("code").performTextInput("ABCD2345")
        onNodeWithText("Use it").performClick()
        waitUntil { entered == 1 }
    }

    @Test
    fun withoutNetworkAProjectsScreenRetries() = runComposeUiTest {
        access.status = AccessStatus.Unknown
        val code = AccessCodeDesign { state, actions -> if (state.offline) BasicText("Again", Modifier.clickable(onClick = actions.onRetry)) }
        open(emptyList(), requireCode = true, designs = arrayOf(code))
        access.status = AccessStatus.Granted
        onNodeWithText("Again").performClick()
        waitUntil { entered == 1 }
    }

    @Test
    fun aProjectsScreenConfirmsTheEmail() = runComposeUiTest {
        var done = 0
        val own = VerifyEmailDesign { state, actions ->
            Column {
                BasicText("Sent to ${state.email}, ${if (state.waitSeconds > 0) "wait" else "ask again"}")
                BasicText("Other account", Modifier.clickable(onClick = actions.onLeave))
            }
        }
        val viewModel = VerifyEmailViewModel(unconfirmed, FakeSession())
        val factory = object : MetroViewModelFactory() {
            override val viewModelProviders: Map<KClass<out ViewModel>, () -> ViewModel> = mapOf(VerifyEmailViewModel::class to { viewModel })
        }
        setContent {
            CompositionLocalProvider(LocalScreenDesigns provides ScreenDesigns(setOf(own)), LocalMetroViewModelFactory provides factory) {
                KeelTheme { VerifyEmailStep(unconfirmed).Content(onDone = { done++ }) }
            }
        }
        onNodeWithText("Sent to ana@keel.test, wait").assertExists()
        onNodeWithText("Other account").performClick()
        waitUntil { "logout" in auth.calls }
        assertEquals(0, done)
    }

    @Test
    fun aProjectsScreenAsksForTheEmailToPublishOnlyWhenItIsNeeded() = runComposeUiTest {
        val own = VerifyToPublishDesign { state, actions -> BasicText("Confirm ${state.email}", Modifier.clickable(onClick = actions.onLeave)) }
        val viewModel = VerifyToPublishViewModel(unconfirmed, FakeSession())
        setContent {
            CompositionLocalProvider(LocalScreenDesigns provides ScreenDesigns(setOf(own))) { KeelTheme { VerifyToPublishHost(viewModel) } }
        }
        onNodeWithText("Confirm ana@keel.test").assertDoesNotExist()
        viewModel.onDenied()
        waitUntil { onAllNodesWithText("Confirm ana@keel.test").fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("Confirm ana@keel.test").performClick()
        waitForIdle()
        onNodeWithText("Confirm ana@keel.test").assertDoesNotExist()
    }

    @Test
    fun theSummaryBringsWhatWasChosenAndItsNote() {
        val state = OnboardingUiState(firstName = "Ana", summary = listOf(SummaryLine("pin", "Your branch", "Downtown"), SummaryLine("bell", "Notices", "Yes", hero = false)))
        val shown = state.toSummaryState(editing = false)
        assertEquals(listOf(ChosenLine("pin", "Your branch", "Downtown"), ChosenLine("bell", "Notices", "Yes", highlight = false)), shown.chosen)
        assertEquals(Texts.Access.Summary.changeLater, shown.note)
        assertEquals("Look around", state.copy(exploringNote = "Look around").toSummaryState(editing = false).note)
    }
}
