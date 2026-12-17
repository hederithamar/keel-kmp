package dev.keel.foundation.network

import io.ktor.client.plugins.api.createClientPlugin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

/**
 * App Check: proof that a request comes from the real app (Play Integrity on Android, App Attest on iPhone).
 * Each platform installs at startup how to get the token ([install]); the HTTP client puts it in the
 * `X-Firebase-AppCheck` header of requests to Firestore and sign-in ([AppCheckHeader]).
 *
 * It currently runs in **monitoring mode**: Firebase counts requests with and without a token, but rejects none. Desktop
 * has no way to prove it is the app (there is no Play Integrity or App Attest), so it installs nothing and its requests
 * go out without a token.
 *
 * If getting the token fails or takes longer than [TIMEOUT_MS] (no network, simulator without a registered debug token),
 * the request goes out without it: in monitoring mode nothing changes for the user.
 */
object AppCheckTokens {
    private var provider: (suspend () -> String?)? = null

    /** The platform says how to request the token (the Firebase SDK caches and renews it on its own). */
    fun install(provider: suspend () -> String?) {
        this.provider = provider
    }

    internal val installed: Boolean get() = provider != null

    internal suspend fun token(): String? {
        val get = provider ?: return null
        return try {
            withTimeoutOrNull(TIMEOUT_MS) { get() }?.takeIf { it.isNotBlank() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private const val TIMEOUT_MS = 3_000L
}

/** The Firebase services that check App Check and that the app calls directly (Firestore and sign-in). */
private val APP_CHECK_HOSTS = setOf(
    "firestore.googleapis.com",
    "identitytoolkit.googleapis.com",
    "securetoken.googleapis.com",
)

/** Adds the App Check token to requests to [APP_CHECK_HOSTS]; not to anything else (Hosting, the site). */
internal val AppCheckHeader = createClientPlugin("AppCheckHeader") {
    onRequest { request, _ ->
        if (!AppCheckTokens.installed || request.url.host !in APP_CHECK_HOSTS) return@onRequest
        AppCheckTokens.token()?.let { request.headers.append("X-Firebase-AppCheck", it) }
    }
}

/** For tests: which hosts get the token. */
internal fun appCheckApplies(host: String) = host in APP_CHECK_HOSTS
