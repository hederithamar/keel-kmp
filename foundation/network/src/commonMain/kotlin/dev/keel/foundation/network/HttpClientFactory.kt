package dev.keel.foundation.network

import io.ktor.http.encodedPath
import dev.keel.foundation.common.AppConfig
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * The HTTP engine for this platform (OkHttp on Android and desktop, Darwin on iOS). Explicit rather than picked from the
 * classpath: if the engine dependency is missing, it fails at compile time and not with the app open (that happened on iOS).
 */
internal expect fun httpEngine(): HttpClientEngineFactory<*>

internal fun createHttpClient(config: AppConfig): HttpClient =
    TestEngine.engine?.let { engine -> HttpClient(engine) { setUp(config) } } ?: HttpClient(httpEngine()) { setUp(config) }

/**
 * For tests that open the whole app: with an [engine] (Ktor's `MockEngine`), the app's client answers from it instead of
 * going out to the network; everything else about the client stays the real one. No app sets it.
 */
object TestEngine {
    var engine: HttpClientEngine? = null
}

private fun HttpClientConfig<*>.setUp(config: AppConfig) {
    expectSuccess = true
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true; explicitNulls = false })
    }
    // The network log carries URLs with invitation codes and the app key: only when requested (keel.logNetwork in
    // local.properties); a release build does not compile with it.
    if (config.logNetwork) install(Logging) { level = LogLevel.INFO }
    // On a poor network, don't wait a minute: the error is shown with "Retry".
    install(HttpTimeout) {
        connectTimeoutMillis = 15_000
        requestTimeoutMillis = 30_000
        socketTimeoutMillis = 20_000
    }
    // The App Check token on requests to Firestore and sign-in (if the platform installed it; see AppCheckTokens).
    install(AppCheckHeader)
    // Debug only (DebugOverrides.offline, for tests): every request fails as if offline.
    install(DebugOffline)
    // Counts requests per server (before redirecting them to the emulator): tests cap what a session
    // spends (NetworkStats).
    install(CountRequests)
    // Debug only (DebugOverrides.emulator, for tests): Firestore and sign-in go to the local emulator.
    install(DebugEmulator)
    // No default Content-Type: each call sets its own (JSON with contentType(), forms with submitForm).
    defaultRequest { url(config.baseUrl) }
}

/** "No network" for automated tests: with [DebugOverrides.offline], no request goes out (it fails as if offline). */
private val DebugOffline = io.ktor.client.plugins.api.createClientPlugin("DebugOffline") {
    onRequest { _, _ -> if (dev.keel.foundation.common.DebugOverrides.offline) throw kotlinx.io.IOException("no network (debug)") }
}

/**
 * How many requests the app has made to each server since it started. Each Firestore request costs at least one
 * read (an empty query too), so it measures what a session spends: `DesktopSmokeTest` caps it
 * so that a change that makes it spike (polling, a whole list) shows up in tests and not on the bill.
 */
object NetworkStats {
    private val counts = mutableMapOf<String, Int>()

    fun count(host: String) { counts[host] = (counts[host] ?: 0) + 1 }

    /** Requests to a server whose name contains [host] ("firestore"). */
    fun requests(host: String): Int = counts.filterKeys { host in it }.values.sum()

    fun snapshot(): Map<String, Int> = counts.toMap()

    private val detail = mutableMapOf<String, Int>()

    /** On Firestore, also per collection ("users", "liveStreams:runQuery"): shows what is read the most. */
    fun countPath(path: String, body: Any? = null) {
        val after = path.substringAfter("/documents", "").trim('/')
        val query = path.endsWith(":runQuery")
        // For a query, the collection it asks for (it is in the body): otherwise they all come out together and you can't tell which weighs most.
        val collection = if (query) body?.let { COLLECTION.find(it.toString())?.groupValues?.get(1) } else null
        val key = (collection ?: after.substringBefore('/').substringBefore(':').ifEmpty { "(root)" }) + (if (query) " (query)" else "") // fixed-text: name of the request counter, for developers
        detail[key] = (detail[key] ?: 0) + 1
    }

    private val COLLECTION = Regex(""""collectionId":"([A-Za-z_-]+)"""")

    fun firestoreDetail(): Map<String, Int> = detail.entries.sortedByDescending { it.value }.associate { it.key to it.value }
}

private val CountRequests = io.ktor.client.plugins.api.createClientPlugin("CountRequests") {
    onRequest { request, content ->
        NetworkStats.count(request.url.host)
        if ("firestore" in request.url.host) NetworkStats.countPath(request.url.encodedPath, content)
    }
}

/**
 * With [DebugOverrides.emulator], requests to Firestore, Firebase sign-in, Hosting and the functions go to the local emulator
 * (`firebase emulators:start`, ports 8080, 9099, 5005 and 5001) instead of Google: tests
 * do not depend on the internet or on what is published (a VPN that inspects HTTPS used to break them). Everything else (YouTube,
 * images) stays the same. The Firestore emulator accepts the Auth emulator's tokens and applies the rules.
 */
private val DebugEmulator = io.ktor.client.plugins.api.createClientPlugin("DebugEmulator") {
    onRequest { request, _ ->
        val host = dev.keel.foundation.common.DebugOverrides.emulator ?: return@onRequest
        val (port, prefix) = when {
            request.url.host == "firestore.googleapis.com" -> 8080 to ""
            request.url.host == "identitytoolkit.googleapis.com" || request.url.host == "securetoken.googleapis.com" -> 9099 to "/" + request.url.host
            // The Hosting content (screens, directory, configuration): the one from this same commit, served here.
            request.url.host.endsWith(".web.app") -> 5005 to ""
            // The functions: "us-central1-my-project.cloudfunctions.net/name" is "/my-project/us-central1/name" there.
            request.url.host.endsWith(FUNCTIONS) -> 5001 to functionsPath(request.url.host)
            else -> return@onRequest
        }
        val path = request.url.encodedPath
        request.url.protocol = io.ktor.http.URLProtocol.HTTP
        request.url.host = host
        request.url.port = port
        request.url.encodedPath = prefix + path
    }
}

private const val FUNCTIONS = ".cloudfunctions.net"

/** "/my-project/us-central1", from "us-central1-my-project.cloudfunctions.net" (a region is "us-central1"). */
internal fun functionsPath(host: String): String {
    val name = host.removeSuffix(FUNCTIONS)
    val region = REGION.find(name)?.value.orEmpty()
    return "/" + name.removePrefix("$region-") + "/" + region
}

private val REGION = Regex("^[a-z]+-[a-z]+[0-9]+")
