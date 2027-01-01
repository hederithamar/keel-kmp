package dev.keel.app.desktop

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import dev.keel.app.KeelApp
import dev.keel.app.createAppGraph
import dev.keel.foundation.common.AppIdentity
import dev.keel.foundation.common.Texts
import dev.keel.foundation.data.local.InMemorySecureStore
import kotlin.test.Test

/**
 * The desktop smoke test: the whole app (the same [KeelApp] as the window) inside a Compose test, with the
 * fake backend. It checks that it starts, that the demo account signs in, that it reaches home through
 * onboarding, that in Profile › My roles a code is created and redeemed, and that changing the language stays there. If a change breaks the graph, navigation or startup, it fails here without opening a window.
 */
@OptIn(ExperimentalTestApi::class)
class DesktopSmokeTest {
    private fun ComposeUiTest.texts(): List<String> = onAllNodes(hasText("", substring = true)).fetchSemanticsNodes().flatMap { n ->
        if (SemanticsProperties.Text in n.config) n.config[SemanticsProperties.Text].map { it.text } else emptyList()
    }

    private fun ComposeUiTest.has(text: String) = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitFor(text: String, seconds: Int = 30) =
        waitUntil("\"$text\" in view", seconds * 1_000L) { has(text) }

    /** Taps and the keyboard, on the UI thread: desktop navigation demands its main thread. */
    private fun ui(action: () -> Unit) = javax.swing.SwingUtilities.invokeAndWait(action)

    private fun ComposeUiTest.tap(text: String) {
        // If it ended up lower in a list, scroll down to it before tapping it.
        ui { runCatching { onAllNodesWithText(text, substring = true)[0].performScrollTo() } }
        waitForIdle()
        ui { onAllNodesWithText(text, substring = true)[0].performClick() }
        waitForIdle()
    }

    @Test
    fun startsSignsInWithTheDemoAccountAndReachesHome() = runComposeUiTest {
        // The walkthrough looks for and taps English texts across the whole app: the language is fixed so it does not depend on this
        // computer's. Through the setting, which is what the app reads on starting: another test may have left one stored.
        val graph = createAppGraph(secureStore = InMemorySecureStore())
        graph.languageSettings.set("en")
        setContent { KeelApp(graph) }
        runCatching {
            walkthrough()
            changesLanguageInPlace { graph.languageSettings.set("es") }
        }.onFailure {
            println("SMOKE FAILED: ${it::class.simpleName}: ${it.message?.take(300)}")
            println("SMOKE SCREEN: " + texts().take(40).joinToString(" | ") { t -> t.take(50) })
        }.also { graph.languageSettings.set(null) }.getOrThrow()
    }

    /** Changing the language repaints the app, and the person stays on the screen they were on (My roles). */
    private fun ComposeUiTest.changesLanguageInPlace(change: () -> Unit) {
        val before = Texts.Roles.redeemTitle
        check(has(before)) { "It is not on My roles" }
        ui(change)
        waitForIdle()
        val after = Texts.Roles.redeemTitle
        check(after != before) { "The language did not change" }
        waitFor(after)
    }

    /** The steps an optional module or the project adds, if any: "Not now" on each one, and out of the final summary. */
    private fun ComposeUiTest.skipOptionalSteps() {
        val home = "Hello, Demo"
        val summary = Texts.Access.Summary.changeLater
        repeat(10) {
            waitUntil("home, a step or the summary", 30_000L) { has(home) || has(summary) || has(Texts.Access.notNow) }
            when {
                has(home) -> return
                has(summary) -> tap(Texts.Access.Summary.enter(app = AppIdentity.NAME))
                else -> tap(Texts.Access.notNow)
            }
        }
    }

    /** The field with this id, on itself or on its frame. */
    private fun field(id: String) = hasSetTextAction() and (hasTestTag(id) or hasAnyAncestor(hasTestTag(id)))

    private fun ComposeUiTest.walkthrough() {
        // By their ids: a project can bring its own sign-in screen (LoginDesign).
        waitUntil("sign-in in view", 30_000L) { onAllNodes(field("login.email")).fetchSemanticsNodes().isNotEmpty() }
        ui { onNode(field("login.email")).performTextInput("demo@keel.dev") }
        ui { onNode(field("login.password")).performTextInput("123456") }
        ui { onNodeWithTag("login.enter").performClick() }
        waitForIdle()
        waitFor("Get started")
        tap("Get started")
        waitFor("I have read and accept")
        tap("I have read and accept")
        tap("Accept and continue")
        skipOptionalSteps()

        // The home the server assembles (the packaged one, with the fake backend), already with the account's name.
        waitFor("Hello, Demo")
        // Its sections arrive after the greeting.
        waitFor("Shortcuts")

        // Profile: its options, which a layout also assembles.
        tap("Your profile")
        waitFor("Sign out")
        check(has("Change name") && has("Saved".uppercase())) { "Profile did not paint its options" }

        // My roles, with the demo ones: the account is an owner, creates a «Staff» code and redeems it itself.
        tap("My roles".uppercase())
        waitFor("Owner of Sample organization")
        tap("Create code")
        waitFor("Code ready")
        val code = onNodeWithTag("roles.code-created").fetchSemanticsNode().config[SemanticsProperties.Text].first().text
        tap("Close")
        ui { onNodeWithTag("roles.code").performTextInput(code) }
        waitForIdle()
        // By its id: «Redeem» is also part of the section title.
        ui { onNodeWithTag("roles.redeem").performClick() }
        waitForIdle()
        waitFor("Staff at Downtown branch")
    }
}
