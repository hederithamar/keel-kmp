package dev.keel.foundation.auth

import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.AppIdentity
import dev.keel.foundation.common.AppLanguage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import dev.keel.foundation.common.DesktopGoogleOAuth
import com.sun.net.httpserver.HttpServer
import java.awt.Desktop
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.coroutines.resume

/**
 * Desktop: "Continue with Google" in the system browser (OAuth 2.0 for installed apps, with PKCE).
 * The app opens a local port, the browser returns there with the code, it is exchanged for an ID token and that token goes into
 * Firebase the same way as on mobile. Without a "Desktop" client configured ([DesktopGoogleOAuth]), the button does not appear.
 */
@Composable
actual fun rememberGoogleSignInLauncher(webClientId: String?): GoogleSignInLauncher? {
    val clientId = DesktopGoogleOAuth.clientId ?: return null
    val secret = DesktopGoogleOAuth.clientSecret
    if (!Desktop.isDesktopSupported()) return null
    return remember(clientId) { GoogleSignInLauncher { DesktopGoogleSignIn.signIn(clientId, secret) } }
}

internal object DesktopGoogleSignIn {
    private const val AUTH = "https://accounts.google.com/o/oauth2/v2/auth"
    private const val TOKEN = "https://oauth2.googleapis.com/token"
    private const val TIMEOUT_MS = 5 * 60_000L

    suspend fun signIn(clientId: String, secret: String?): GoogleSignInResult = withContext(Dispatchers.IO) {
        val verifier = random(48)
        val challenge = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
        val state = random(16)
        val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
        val redirect = "http://127.0.0.1:${server.address.port}"
        try {
            val code = withTimeoutOrNull(TIMEOUT_MS) {
                suspendCancellableCoroutine<Result<String>> { cont -> listen(server, clientId, challenge, state, cont) }
            } ?: return@withContext GoogleSignInResult.Cancelled
            if (code.isFailure) {
                return@withContext if (code.exceptionOrNull()?.message == "access_denied") GoogleSignInResult.Cancelled
                else GoogleSignInResult.Failure(code.exceptionOrNull()?.message)
            }
            val idToken = exchange(clientId, secret, code.getOrThrow(), verifier, redirect)
                ?: return@withContext GoogleSignInResult.Failure("Google did not return a token") // fixed-text: never reaches the screen; sign-in and sign-up show their own message
            GoogleSignInResult.Success(idToken)
        } catch (e: Exception) {
            GoogleSignInResult.Failure(e.message)
        } finally {
            server.stop(0)
        }
    }

    /** Opens the browser at Google's consent screen and waits for its return to the local port with the code. */
    private fun listen(server: HttpServer, clientId: String, challenge: String, state: String, cont: CancellableContinuation<Result<String>>) {
        server.createContext("/") { exchange ->
            val params = exchange.requestURI.rawQuery.orEmpty().split("&").mapNotNull {
                val i = it.indexOf('=')
                if (i < 0) null else it.substring(0, i) to java.net.URLDecoder.decode(it.substring(i + 1), Charsets.UTF_8)
            }.toMap()
            val ok = params["state"] == state && params["code"] != null
            val body = page(if (ok) Texts.Auth.Browser.done(app = AppIdentity.NAME) else Texts.Auth.Browser.failed(app = AppIdentity.NAME))
            exchange.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
            if (cont.isActive) {
                cont.resume(if (ok) Result.success(params.getValue("code")) else Result.failure(Exception(params["error"] ?: "state")))
            }
        }
        server.start()
        val url = AUTH + "?" + listOf(
            "client_id" to clientId,
            "redirect_uri" to "http://127.0.0.1:${server.address.port}",
            "response_type" to "code",
            "scope" to "openid email profile",
            "code_challenge" to challenge,
            "code_challenge_method" to "S256",
            "state" to state,
            "prompt" to "select_account",
        ).joinToString("&") { (k, v) -> "$k=" + URLEncoder.encode(v, Charsets.UTF_8) }
        Desktop.getDesktop().browse(URI(url))
    }

    private fun exchange(clientId: String, secret: String?, code: String, verifier: String, redirect: String): String? {
        val form = listOfNotNull(
            "code" to code,
            "client_id" to clientId,
            secret?.let { "client_secret" to it },
            "redirect_uri" to redirect,
            "grant_type" to "authorization_code",
            "code_verifier" to verifier,
        ).joinToString("&") { (k, v) -> "$k=" + URLEncoder.encode(v, Charsets.UTF_8) }
        val response = HttpClient.newHttpClient().send(
            HttpRequest.newBuilder(URI(TOKEN))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build(),
            HttpResponse.BodyHandlers.ofString(),
        )
        val json = Json.parseToJsonElement(response.body()).jsonObject
        return json["id_token"]?.jsonPrimitive?.content
    }

    private fun random(bytes: Int): String {
        val b = ByteArray(bytes)
        SecureRandom().nextBytes(b)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b)
    }

    private fun page(message: String) = """
        <!doctype html><html lang="${AppLanguage.code}"><head><meta charset="utf-8"><title>${AppIdentity.NAME}</title></head>
        <body style="font-family: system-ui; background:#F4F6F9; color:#0A1C30; display:flex; align-items:center;
        justify-content:center; height:100vh; margin:0"><p style="font-size:18px">$message</p></body></html>
    """.trimIndent().toByteArray()
}
