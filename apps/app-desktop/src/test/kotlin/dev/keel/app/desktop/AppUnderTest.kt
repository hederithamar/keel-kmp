package dev.keel.app.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import dev.keel.app.AppGraph
import dev.keel.app.KeelApp
import dev.keel.app.createAppGraph
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.common.AppLanguage
import dev.keel.foundation.common.DebugOverrides
import dev.keel.foundation.data.firestore.FirestoreValue.map
import dev.keel.foundation.data.firestore.FirestoreValue.str
import dev.keel.foundation.data.local.InMemorySecureStore
import dev.keel.foundation.network.TestEngine
import dev.keel.foundation.testing.FakeFirestore
import dev.keel.foundation.testing.answerQueries
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodedPath
import io.ktor.http.headersOf
import java.nio.file.Files
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * The whole app (its real graph and its real client) inside a test, without a phone or a network: Firestore ([server]) and
 * sign-in are fake, and the screens are the packaged ones. Ana is already registered and inside.
 *
 * It is the place to test a walkthrough that crosses features ("it is turned off on the server and home stops showing it"):
 * seconds, along with the other tests. An end-to-end flow (`.maestro/`) is only for what belongs to the phone. It does not
 * apply Firestore's rules: those have their tests on the server.
 */
@OptIn(ExperimentalTestApi::class)
class AppUnderTest private constructor(private val test: ComposeUiTest, val server: FakeFirestore) {
    private val secureStore = InMemorySecureStore()
    private var graph by mutableStateOf<AppGraph?>(null)

    private val engine = MockEngine { request ->
        val path = request.url.encodedPath
        when {
            request.url.host == "firestore.googleapis.com" -> server.answer(this, request)
            path.endsWith("accounts:signInWithPassword") || path.endsWith("/token") ->
                respond(SESSION, headers = headersOf(HttpHeaders.ContentType, "application/json"))
            else -> respond("", HttpStatusCode.NotFound)
        }
    }

    /** Opens the app, or closes it and opens it again: what is on the phone and on the server stays. */
    fun open() {
        TestEngine.engine = engine
        val config = AppConfig(
            firebaseApiKey = "test", firebaseProjectId = PROJECT, layoutsBaseUrl = null, googleWebClientId = null, appleSignIn = false, useFakeBackend = false,
        )
        ui { graph = createAppGraph(secureStore, config) }
        waitFor(home or id("login.email"))
        if (isThere(id("login.email"))) signIn()
        waitFor(home)
    }

    private fun signIn() {
        type(id("login.email"), "ana@keel.test")
        type(id("login.password"), "123456")
        tap(id("login.enter"))
    }

    private val home get() = text("Hello, Ana")

    fun id(id: String) = hasTestTag(id)
    fun text(text: String) = hasText(text, substring = true)

    fun isThere(target: SemanticsMatcher): Boolean = test.onAllNodes(target).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()

    /** Waits for [target] to exist; if it does not come, it says what was on screen. */
    fun waitFor(target: SemanticsMatcher) = until("missing: ${target.description}") { isThere(target) }

    fun waitUntilGone(target: SemanticsMatcher) = until("still there: ${target.description}") { !isThere(target) }

    /** Waits for what is turned off on the server to reach the app: before that, it opens. */
    fun waitForLocks() = until("no section is turned off") { graph?.sectionLocks?.fromApp?.value.orEmpty().isNotEmpty() }

    /** Taps [target]; if it is lower in a list, it scrolls down to it first. */
    fun tap(target: SemanticsMatcher) {
        scrollTo(target)
        ui { test.onAllNodes(target)[0].performClick() }
        test.waitForIdle()
    }

    fun type(field: SemanticsMatcher, text: String) {
        scrollTo(field)
        // The id may be on the field or on its frame.
        ui { test.onAllNodes(hasSetTextAction() and (field or hasAnyAncestor(field)))[0].performTextInput(text) }
        test.waitForIdle()
    }

    /** Leaves [target] in view: it waits for it to be there or for the screen's list to have it. */
    fun scrollTo(target: SemanticsMatcher) {
        until("missing: ${target.description}") {
            isThere(target) || test.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes(false).indices.any { i ->
                runCatching { ui { test.onAllNodes(hasScrollToNodeAction())[i].performScrollToNode(target) } }.isSuccess
            }
        }
        // In a list it is already in view; on a page that scrolls, it has to be brought so the tap reaches it.
        runCatching { ui { test.onAllNodes(target)[0].performScrollTo() } }
        test.waitForIdle()
    }

    private fun until(problem: String, ready: () -> Boolean) {
        try {
            test.waitUntil(timeoutMillis = 10_000) { ready() }
        } catch (e: Throwable) {
            throw AssertionError("$problem. On screen: ${onScreen()}", e)
        }
    }

    private fun onScreen(): String = test.onAllNodes(SemanticsMatcher("everything") { true }).fetchSemanticsNodes(false).flatMap { node ->
        node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + listOfNotNull(node.config.getOrNull(SemanticsProperties.TestTag)?.let { "#$it" })
    }.distinct().take(60).joinToString(" | ") { it.take(50) }

    /** Taps go on the UI thread: desktop navigation demands it. */
    private fun ui(action: () -> Unit) = test.runOnUiThread(action)

    companion object {
        const val UID = "ana"
        private const val PROJECT = "keel-test"
        private const val SESSION = """{"localId":"$UID","email":"ana@keel.test","displayName":"Ana López","idToken":"t","refreshToken":"r","expiresIn":"3600",""" +
            """"id_token":"t","refresh_token":"r","user_id":"$UID","expires_in":"3600"}"""

        /** Runs [steps] with the app open and Ana inside; [setUp] leaves the server ready before opening it. */
        fun launch(setUp: FakeFirestore.() -> Unit = {}, steps: AppUnderTest.() -> Unit) {
            // The drawing library keeps the folder it already uses; the app starts in its own, empty.
            val before = System.getProperty("user.home")
            System.getProperty("skiko.data.path") ?: System.setProperty("skiko.data.path", "$before/.skiko")
            val phone = Files.createTempDirectory("app-under-test").toFile()
            System.setProperty("user.home", phone.path)
            val server = FakeFirestore(PROJECT).apply {
                answerQueries()
                put("users/$UID", buildJsonObject {
                    put("name", str("Ana López"))
                    put("email", str("ana@keel.test"))
                    // Any version from here on is accepted (PrivacyNotice.REQUIRED).
                    put("consent", map(buildJsonObject { put("version", str("9999-12-31")) }))
                })
                put("betaTesters/$UID", buildJsonObject { put("uid", str(UID)) })
                setUp()
            }
            AppLanguage.chosen = "en"
            DebugOverrides.enabled = true
            DebugOverrides.noTips = true
            try {
                runComposeUiTest {
                    val app = AppUnderTest(this, server)
                    setContent { app.graph?.let { key(it) { KeelApp(it) } } }
                    app.open()
                    app.steps()
                }
            } finally {
                TestEngine.engine = null
                AppLanguage.chosen = null
                DebugOverrides.enabled = false
                DebugOverrides.noTips = false
                System.setProperty("user.home", before)
                phone.deleteRecursively()
            }
        }
    }
}
