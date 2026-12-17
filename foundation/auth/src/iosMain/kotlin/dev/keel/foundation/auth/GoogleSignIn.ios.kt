@file:OptIn(ExperimentalForeignApi::class, ExperimentalEncodingApi::class)

package dev.keel.foundation.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import platform.AuthenticationServices.ASPresentationAnchor
import platform.AuthenticationServices.ASWebAuthenticationPresentationContextProvidingProtocol
import platform.AuthenticationServices.ASWebAuthenticationSession
import platform.AuthenticationServices.ASWebAuthenticationSessionErrorCodeCanceledLogin
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.NSDictionary
import platform.Foundation.dictionaryWithContentsOfFile
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSURL
import platform.Foundation.NSURLComponents
import platform.Foundation.NSURLQueryItem
import platform.Foundation.NSURLSession
import platform.Foundation.dataTaskWithRequest
import platform.Foundation.dataWithBytes
import platform.Foundation.setHTTPBody
import platform.Foundation.setHTTPMethod
import platform.Foundation.setValue
import platform.Security.SecRandomCopyBytes
import platform.Security.kSecRandomDefault
import platform.UIKit.UIApplication
import platform.UIKit.UIWindow
import platform.darwin.NSObject
import platform.posix.memcpy
import kotlin.coroutines.resume
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * iOS: "Continue with Google" in the system sign-in sheet (ASWebAuthenticationSession), with OAuth 2.0 and
 * PKCE, without the Google SDK. The client is the iOS one Firebase puts in GoogleService-Info.plist (CLIENT_ID and its
 * return scheme, REVERSED_CLIENT_ID); the ID token goes into Firebase the same way as on Android and desktop.
 * Without the plist, or without Firebase ([webClientId] null), the button does not appear.
 */
@Composable
actual fun rememberGoogleSignInLauncher(webClientId: String?): GoogleSignInLauncher? {
    if (webClientId == null) return null
    val client = remember { IosGoogleClient.fromBundle() } ?: return null
    return remember(client) { GoogleSignInLauncher { IosGoogleSignIn.signIn(client) } }
}

internal data class IosGoogleClient(val clientId: String, val scheme: String) {
    companion object {
        fun fromBundle(): IosGoogleClient? {
            val path = NSBundle.mainBundle.pathForResource("GoogleService-Info", "plist") ?: return null
            val plist = NSDictionary.dictionaryWithContentsOfFile(path) ?: return null
            val id = plist["CLIENT_ID"] as? String ?: return null
            val scheme = plist["REVERSED_CLIENT_ID"] as? String ?: return null
            return IosGoogleClient(id, scheme)
        }
    }
}

/** The window the sheet is shown over. A class and not an `object`: Kotlin/Native does not compile an NSObject `object`. */
private class WindowAnchor : NSObject(), ASWebAuthenticationPresentationContextProvidingProtocol {
    @Suppress("DEPRECATION") // keyWindow: the app has a single scene.
    override fun presentationAnchorForWebAuthenticationSession(session: ASWebAuthenticationSession): ASPresentationAnchor =
        UIApplication.sharedApplication.keyWindow ?: UIWindow()
}

// The session and its anchor live while the sheet is open (iOS only keeps weak references).
private val windowAnchor = WindowAnchor()
private var openSession: ASWebAuthenticationSession? = null

internal object IosGoogleSignIn {
    private const val AUTH = "https://accounts.google.com/o/oauth2/v2/auth"
    private const val TOKEN = "https://oauth2.googleapis.com/token"
    private val base64Url = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)

    suspend fun signIn(client: IosGoogleClient): GoogleSignInResult {
        val verifier = base64Url.encode(randomBytes(48))
        val challenge = base64Url.encode(sha256(verifier.encodeToByteArray()))
        val state = base64Url.encode(randomBytes(16))
        val redirect = "${client.scheme}:/oauth2redirect"
        val url = AUTH + "?" + form(
            "client_id" to client.clientId,
            "redirect_uri" to redirect,
            "response_type" to "code",
            "scope" to "openid email profile",
            "code_challenge" to challenge,
            "code_challenge_method" to "S256",
            "state" to state,
            "prompt" to "select_account",
        )
        val callback = withContext(Dispatchers.Main) { authenticate(url, client.scheme) }
            ?: return GoogleSignInResult.Cancelled
        val params = callback.getOrElse { return GoogleSignInResult.Failure(it.message) }
        if (params["state"] != state) return GoogleSignInResult.Failure("state")
        val code = params["code"] ?: return if (params["error"] == "access_denied") GoogleSignInResult.Cancelled
        else GoogleSignInResult.Failure(params["error"])
        val idToken = exchange(client.clientId, code, verifier, redirect)
            ?: return GoogleSignInResult.Failure("Google did not return a token") // fixed-text: never reaches the screen; sign-in and sign-up show their own message
        return GoogleSignInResult.Success(idToken)
    }

    /** Opens the sheet and waits for the return with the URL's parameters; null if the person closed it. */
    private suspend fun authenticate(url: String, scheme: String): Result<Map<String, String>>? =
        suspendCancellableCoroutine { cont ->
            val session = ASWebAuthenticationSession(NSURL(string = url), scheme) { callback, error ->
                openSession = null
                if (!cont.isActive) return@ASWebAuthenticationSession
                when {
                    callback != null -> cont.resume(Result.success(queryOf(callback)))
                    error?.code == ASWebAuthenticationSessionErrorCodeCanceledLogin -> cont.resume(null)
                    else -> cont.resume(Result.failure(Exception(error?.localizedDescription)))
                }
            }
            session.presentationContextProvider = windowAnchor
            openSession = session
            cont.invokeOnCancellation { session.cancel() }
            if (!session.start()) {
                openSession = null
                cont.resume(Result.failure(Exception("Could not open Google sign-in")))
            }
        }

    private fun queryOf(url: NSURL): Map<String, String> =
        NSURLComponents(uRL = url, resolvingAgainstBaseURL = false).queryItems.orEmpty()
            .filterIsInstance<NSURLQueryItem>()
            .mapNotNull { item -> item.value?.let { item.name to it } }
            .toMap()

    /** Exchanges the code for the ID token (an iOS client carries no secret: PKCE protects it). */
    private suspend fun exchange(clientId: String, code: String, verifier: String, redirect: String): String? {
        val body = form(
            "code" to code,
            "client_id" to clientId,
            "redirect_uri" to redirect,
            "grant_type" to "authorization_code",
            "code_verifier" to verifier,
        ).encodeToByteArray()
        val request = NSMutableURLRequest(uRL = NSURL(string = TOKEN)).apply {
            setHTTPMethod("POST")
            setValue("application/x-www-form-urlencoded", forHTTPHeaderField = "Content-Type")
            setHTTPBody(body.toNSData())
        }
        return suspendCancellableCoroutine { cont ->
            val task = NSURLSession.sharedSession.dataTaskWithRequest(request) { data, _, _ ->
                val token = data?.toByteArray()?.decodeToString()?.let { text ->
                    runCatching { Json.parseToJsonElement(text).jsonObject["id_token"]?.jsonPrimitive?.content }.getOrNull()
                }
                if (cont.isActive) cont.resume(token)
            }
            cont.invokeOnCancellation { task.cancel() }
            task.resume()
        }
    }

    private fun form(vararg params: Pair<String, String>) =
        params.joinToString("&") { (k, v) -> "$k=${percentEncode(v)}" }

    private fun percentEncode(value: String): String = buildString {
        for (b in value.encodeToByteArray()) {
            val c = b.toInt().toChar()
            if (c.isLetterOrDigit() && c.code < 128 || c in "-._~") append(c)
            else append('%').append((b.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0'))
        }
    }

    private fun randomBytes(size: Int): ByteArray {
        val bytes = ByteArray(size)
        bytes.usePinned { SecRandomCopyBytes(kSecRandomDefault, size.convert(), it.addressOf(0)) }
        return bytes
    }

    private fun sha256(input: ByteArray): ByteArray {
        val digest = UByteArray(CC_SHA256_DIGEST_LENGTH)
        input.usePinned { i -> digest.usePinned { d -> CC_SHA256(i.addressOf(0), input.size.convert(), d.addressOf(0)) } }
        return digest.toByteArray()
    }

    private fun ByteArray.toNSData(): NSData = usePinned { NSData.dataWithBytes(it.addressOf(0), size.convert()) }

    private fun NSData.toByteArray(): ByteArray {
        val out = ByteArray(length.toInt())
        if (out.isNotEmpty()) out.usePinned { memcpy(it.addressOf(0), bytes, length) }
        return out
    }
}
