@file:OptIn(ExperimentalEncodingApi::class)

package dev.keel.foundation.auth

import androidx.compose.runtime.Composable
import dev.keel.foundation.model.AppleCredential
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Result of "Continue with Apple". */
sealed interface AppleSignInResult {
    data class Success(val credential: AppleCredential) : AppleSignInResult

    /** The person closed the sheet or came back without signing in. Not an error: nothing is shown. */
    data object Cancelled : AppleSignInResult

    data class Failure(val message: String?) : AppleSignInResult
}

/** What it is requested for: signing in, or confirming before deleting the account (then the app's access is also revoked). */
enum class AppleSignInPurpose(internal val mode: String) { SignIn("signin"), DeleteAccount("delete") }

fun interface AppleSignInLauncher {
    suspend fun signIn(): AppleSignInResult
}

/**
 * This platform's "Continue with Apple" launcher, or null if it is not available ([enabled] false, or no
 * site [siteBaseUrl] on Android and desktop). With null the screen hides the button.
 *
 * - iPhone: the system sheet (AuthenticationServices), with Face ID.
 * - Android and desktop: the site's `auth/apple/` page in the browser ([AppleRelay]).
 */
@Composable
expect fun rememberAppleSignInLauncher(
    enabled: Boolean,
    siteBaseUrl: String?,
    purpose: AppleSignInPurpose = AppleSignInPurpose.SignIn,
): AppleSignInLauncher?

/** Secure random bytes (state, key and nonce). */
internal expect fun secureRandomBytes(size: Int): ByteArray

/** Decrypts what Apple's page sends (AES-GCM, the tag at the end as in WebCrypto). */
internal expect fun aesGcmDecrypt(key: ByteArray, iv: ByteArray, cipherText: ByteArray): ByteArray

/**
 * The path through the site's `auth/apple/` page (Android and desktop). The app opens the page with a one-time state and key;
 * the page signs in to Firebase with Apple and returns to the app with the session encrypted with that key. The
 * page only returns to a local port or to the scheme of an app on the list (the one the server publishes).
 */
internal class AppleRelay(
    private val siteBaseUrl: String,
    /** "loopback:<port>" (desktop) or "app:<app id>" (Android). */
    private val returnTo: String,
    private val purpose: AppleSignInPurpose,
) {
    private val state = base64Url.encode(secureRandomBytes(16))
    private val key = secureRandomBytes(32)

    /** The page to open in the browser. What comes after # never leaves the browser. */
    val url: String
        get() = siteBaseUrl.trimEnd('/') + "/auth/apple/#" + listOf(
            "r" to returnTo,
            "s" to state,
            "k" to base64Url.encode(key),
            "m" to purpose.mode,
        ).joinToString("&") { (k, v) -> "$k=$v" }

    /** What the page returned (the return URL's parameters). */
    fun result(params: Map<String, String>): AppleSignInResult {
        if (params["s"] != state) return AppleSignInResult.Failure("state")
        params["e"]?.let { return if (it == "cancelled") AppleSignInResult.Cancelled else AppleSignInResult.Failure(it) }
        val cipher = params["c"] ?: return AppleSignInResult.Failure("no session") // fixed-text: never reaches the screen; sign-in and sign-up show their own message
        val iv = params["iv"] ?: return AppleSignInResult.Failure("no session") // fixed-text: never reaches the screen; sign-in and sign-up show their own message
        val session = try {
            val plain = aesGcmDecrypt(key, base64Url.decode(iv), base64Url.decode(cipher)).decodeToString()
            json.decodeFromString<RelaySession>(plain)
        } catch (e: Exception) {
            return AppleSignInResult.Failure("Could not read the session: ${e.message}") // fixed-text: never reaches the screen; sign-in and sign-up show their own message
        }
        if (session.s != state) return AppleSignInResult.Failure("state")
        return AppleSignInResult.Success(
            AppleCredential.FirebaseSession(session.idToken, session.refreshToken, session.expiresIn, session.name),
        )
    }

    @Serializable
    private data class RelaySession(
        val s: String,
        val idToken: String,
        val refreshToken: String,
        val expiresIn: Long? = null,
        val name: String? = null,
    )

    companion object {
        internal val base64Url = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)
        private val json = Json { ignoreUnknownKeys = true }

        /** A query's parameters (`a=1&b=2`), already decoded. */
        fun query(raw: String?): Map<String, String> = raw.orEmpty().split("&").mapNotNull {
            val i = it.indexOf('=')
            if (i <= 0) null else it.substring(0, i) to percentDecode(it.substring(i + 1))
        }.toMap()

        private fun percentDecode(value: String): String {
            val out = ByteArray(value.length * 3)
            var n = 0
            var i = 0
            while (i < value.length) {
                val c = value[i]
                when {
                    c == '%' && i + 2 < value.length -> {
                        out[n++] = value.substring(i + 1, i + 3).toInt(16).toByte(); i += 3; continue
                    }
                    c == '+' -> out[n++] = ' '.code.toByte()
                    else -> c.toString().encodeToByteArray().forEach { out[n++] = it }
                }
                i++
            }
            return out.copyOf(n).decodeToString()
        }
    }
}
