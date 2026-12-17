package dev.keel.app.desktop

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import dev.keel.app.KeelApp
import dev.keel.app.createAppGraph
import dev.keel.core.common.AppLanguage
import dev.keel.core.data.local.InMemorySecureStore
import kotlin.test.Test

/**
 * The desktop smoke test: the whole app (the same [KeelApp] as the window) inside a Compose test, with the
 * fake backend. It checks that it starts, that the demo account signs in, that it reaches home through
 * onboarding, and that in Profile › My roles a code is created and redeemed. If a change breaks the graph, navigation or startup, it fails here without opening a window.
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
        // The walkthrough looks for and taps Spanish texts across the whole app: the language is fixed so it does not depend on this
        // computer's (without this, on an English one the app comes out in English and does not find «Entrar»).
        AppLanguage.chosen = "es"
        val graph = createAppGraph(secureStore = InMemorySecureStore())
        setContent { KeelApp(graph) }
        runCatching { walkthrough() }.onFailure {
            println("SMOKE FAILED: ${it::class.simpleName}: ${it.message?.take(300)}")
            println("SMOKE SCREEN: " + texts().take(40).joinToString(" | ") { t -> t.take(50) })
            throw it
        }
    }

    private fun ComposeUiTest.walkthrough() {
        waitFor("demo@keel.dev")
        val fields = onAllNodes(hasSetTextAction())
        ui { fields[0].performTextInput("demo@keel.dev") }
        ui { fields[1].performTextInput("123456") }
        tap("Entrar")
        waitFor("Empezar")
        tap("Empezar")
        waitFor("Leí y acepto")
        tap("Leí y acepto")
        tap("Aceptar y continuar")

        // The home the server assembles (the packaged one, with the fake backend), already with the account's name.
        waitFor("Hola, Demo")
        check(has("Accesos")) { "Home did not paint its sections" }

        // Profile: its options, which a layout also assembles.
        tap("Tu perfil")
        waitFor("Cerrar sesión")
        check(has("Cambiar nombre") && has("Guardados".uppercase())) { "Profile did not paint its options" }

        // My roles, with the demo ones: the account is an owner, creates a «Personal» code and redeems it itself.
        tap("Mis funciones".uppercase())
        waitFor("Dueño de Organización de ejemplo")
        tap("Crear código")
        waitFor("Código listo")
        val code = onNodeWithTag("roles.code-created").fetchSemanticsNode().config[SemanticsProperties.Text].first().text
        tap("Cerrar")
        ui { onNodeWithTag("roles.code").performTextInput(code) }
        waitForIdle()
        // By its id: «Canjear» is also part of the section title.
        ui { onNodeWithTag("roles.redeem").performClick() }
        waitForIdle()
        waitFor("Personal de Sucursal Centro")
    }
}
