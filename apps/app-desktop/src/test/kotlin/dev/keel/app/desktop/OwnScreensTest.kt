package dev.keel.app.desktop

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import dev.keel.app.AppGraph
import dev.keel.app.KeelApp
import dev.keel.app.createAppGraph
import dev.keel.feature.access.api.OnboardingDesign
import dev.keel.feature.access.api.OnboardingState
import dev.keel.feature.access.api.OnboardingSummaryDesign
import dev.keel.feature.access.api.PrivacyDesign
import dev.keel.feature.access.api.WelcomeDesign
import dev.keel.feature.login.api.LoginDesign
import dev.keel.feature.profile.api.ChoiceDesign
import dev.keel.feature.profile.api.HiddenContentDesign
import dev.keel.feature.profile.api.ProfileDesign
import dev.keel.feature.profile.api.ProfilePrompt
import dev.keel.feature.profile.api.ProfilePromptDesign
import dev.keel.feature.profile.api.SavedDesign
import dev.keel.feature.profile.api.WhatsNewDesign
import dev.keel.feature.register.api.RegisterDesign
import dev.keel.feature.roles.api.RolesDesign
import dev.keel.feature.startup.api.StartupDesign
import dev.keel.foundation.data.local.InMemorySecureStore
import dev.keel.foundation.navigation.ScreenDesign
import dev.keel.foundation.onboarding.StepControls
import kotlin.test.Test

/**
 * The whole app with its screens drawn by someone else: plain text, nothing from the design system. It goes through sign-up,
 * sign-in, onboarding, Profile and My roles with the fake backend: what the screens do does not depend on how they look.
 */
@OptIn(ExperimentalTestApi::class)
class OwnScreensTest {
    /** A page with its own title, to know it is this one and not the base's. */
    @Composable
    private fun Page(title: String, content: @Composable () -> Unit) = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        BasicText("own:$title")
        content()
    }

    @Composable
    private fun Tap(text: String, onClick: () -> Unit) = BasicText("[$text]", Modifier.clickable(onClick = onClick))

    private val designs: Set<ScreenDesign> = setOf(
        StartupDesign { state, _ -> Page("startup") { BasicText(state.message) } },
        LoginDesign { state, actions ->
            Page("login") {
                BasicTextField(state.email, actions.onEmail, Modifier.testTag("email"))
                BasicTextField(state.password, actions.onPassword, Modifier.testTag("password"))
                Tap("enter", actions.onSubmit)
                Tap("register", actions.onRegister)
            }
        },
        RegisterDesign { state, actions ->
            Page("register") {
                Tap("submit", actions.onSubmit)
                if (state.nameEmpty) BasicText("no name")
                Tap("have account", actions.onBack)
            }
        },
        object : OnboardingDesign {
            @Composable
            override fun Content(state: OnboardingState, controls: StepControls, step: @Composable (Modifier) -> Unit) = Column(Modifier.fillMaxSize()) {
                BasicText("own:step ${state.stepId}")
                controls.onSkip?.let { Tap("skip", it) }
                controls.onClose?.let { Tap("close", it) }
                step(Modifier.weight(1f))
            }
        },
        WelcomeDesign { state, actions -> Page("welcome ${state.firstName}") { Tap("start", actions.onStart) } },
        PrivacyDesign { state, actions ->
            Page("privacy") {
                Tap(if (state.accepted) "ticked" else "tick", actions.onToggle)
                Tap("accept", actions.onAccept)
            }
        },
        OnboardingSummaryDesign { _, actions -> Page("summary") { Tap("go in", actions.onEnter) } },
        ProfileDesign { state, actions ->
            Page("profile ${state.user.name}") {
                Tap("name", actions.onChangeName)
                state.groups.flatMap { it.options }.forEach { option -> Tap(option.id) { actions.onOption(option) } }
            }
        },
        ProfilePromptDesign { prompt, actions ->
            Column {
                when (prompt) {
                    is ProfilePrompt.ChangeName -> Tap("rename") { actions.onSaveName("Zoe") }
                    ProfilePrompt.DeleteAccount -> Tap("keep it", actions.onDismiss)
                    else -> BasicText("$prompt")
                }
            }
        },
        ChoiceDesign { state, actions ->
            Page("choice ${state.id}") { state.options.forEach { option -> Tap(option.id + if (option.selected) "*" else "") { actions.onChoose(option) } } }
        },
        SavedDesign { state, actions -> Page("saved ${state.items.size}") { Tap("back", actions.onBack) } },
        WhatsNewDesign { _, actions -> Page("news") { Tap("back", actions.onBack) } },
        HiddenContentDesign { state, actions -> Page("hidden ${state.hidden.isEmpty}") { Tap("back", actions.onBack) } },
        RolesDesign { state, actions ->
            Page("roles") {
                state.mine.forEach { BasicText(it.text) }
                state.options.firstOrNull()?.let { Tap("give") { actions.onInvite(it) } }
                state.invite?.let { invite -> Tap("use the code") { actions.onInviteShown(); actions.onCode(invite.code) } }
                if (state.code.isNotEmpty()) Tap("redeem", actions.onRedeem)
                Tap("back", actions.onBack)
            }
        },
    )

    private fun ui(action: () -> Unit) = javax.swing.SwingUtilities.invokeAndWait(action)

    private fun ComposeUiTest.waitFor(text: String) =
        waitUntil("\"$text\" in view", 30_000L) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.tap(text: String) {
        waitFor("[$text]")
        ui { runCatching { onAllNodesWithText("[$text]")[0].performScrollTo() } }
        waitForIdle()
        ui { onAllNodesWithText("[$text]")[0].performClick() }
        waitForIdle()
    }

    @Test
    fun theWholeAppWorksWithScreensOfItsOwn() = runComposeUiTest {
        val graph = createAppGraph(secureStore = InMemorySecureStore())
        graph.languageSettings.set("en")
        val own = object : AppGraph by graph {
            override val screenDesigns = designs
        }
        setContent { KeelApp(own) }
        runCatching { walkthrough() }.onFailure {
            println("OWN SCREENS: " + onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).fetchSemanticsNodes().joinToString(" | ") { n -> n.config[SemanticsProperties.Text].joinToString() })
        }.also { graph.languageSettings.set(null) }.getOrThrow()
    }

    private fun ComposeUiTest.walkthrough() {
        // Sign-up says what is missing and goes back; then the demo account signs in.
        tap("register")
        tap("submit")
        waitFor("no name")
        tap("have account")
        waitUntil { onAllNodes(hasTestTag("email")).fetchSemanticsNodes().isNotEmpty() }
        ui { onNodeWithTag("email").performTextInput("demo@keel.dev") }
        ui { onNodeWithTag("password").performTextInput("123456") }
        tap("enter")

        // Onboarding: the base's steps and, if the app carries optional ones, they are skipped and the summary follows.
        waitFor("own:welcome Demo")
        tap("start")
        tap("tick")
        tap("accept")
        skipOptionalSteps()

        // Home is the project's: here, the example. Profile already has the account's options.
        waitFor("Your profile")
        ui { onAllNodesWithText("Your profile", substring = true)[0].performClick() }
        waitFor("own:profile Demo")
        tap("name")
        tap("rename")
        waitFor("own:profile Zoe")
        tap("profile.delete-account")
        tap("keep it")
        tap("profile.saved")
        waitFor("own:saved 0")
        tap("back")
        tap("profile.content-hidden")
        waitFor("own:hidden true")
        tap("back")
        tap("profile.step.apariencia")
        waitFor("own:choice apariencia")
        tap("dark")
        waitFor("[dark*]")
        tap("close")

        // My roles: creates a code and redeems it itself.
        tap("profile.my-roles")
        waitFor("Owner of Sample organization")
        tap("give")
        tap("use the code")
        tap("redeem")
        waitFor("Staff at Downtown branch")
        tap("back")
        tap("profile.sign-out")
        waitFor("own:login")
    }

    private fun ComposeUiTest.skipOptionalSteps() {
        fun has(text: String) = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        while (true) {
            waitUntil("an optional step, the summary or home", 30_000L) { has("[skip]") || has("[go in]") || has("Hello, Demo") }
            if (has("Hello, Demo")) return
            tap(if (has("[go in]")) "go in" else "skip")
        }
    }
}
