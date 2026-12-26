package dev.keel.foundation.data.remote

import dev.keel.foundation.common.attempt
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.ContentGate
import dev.keel.foundation.domain.GateReply
import dev.keel.foundation.domain.SessionRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.Provider
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** [ContentGate] with the session of whoever is using the app. */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class SessionContentGate(
    private val session: SessionRepository,
    private val tokens: AccessTokenProvider,
    private val httpClient: Provider<HttpClient>,
) : ContentGate {
    override val account: String? get() = session.currentUser.value?.id
    override val accounts: Flow<String?> = session.currentUser.map { it?.id }.distinctUntilChanged()

    override suspend fun catalog(gate: String, etag: String?): GateReply = ask("$gate/catalog", etag)

    override suspend fun file(gate: String, slug: String, path: String): GateReply = ask("$gate/content/$slug/$path")

    override suspend fun contents(gate: String): GateReply = ask("$gate/contents")

    override suspend fun session(): String? = attempt { tokens.accessToken() }.getOrNull()

    private suspend fun ask(url: String, etag: String? = null): GateReply = attempt {
        // The session never travels in the clear, whatever address the manifest brings.
        val token = tokens.accessToken()?.takeIf { url.startsWith("https://") } ?: return@attempt GateReply.Unavailable
        val response = httpClient().get(url) {
            expectSuccess = false
            header(HttpHeaders.Authorization, "Bearer $token")
            etag?.let { header(HttpHeaders.IfNoneMatch, it) }
        }
        when {
            response.status == HttpStatusCode.NotModified -> GateReply.Unchanged
            response.status == HttpStatusCode.Forbidden || response.status == HttpStatusCode.NotFound -> GateReply.Denied
            response.status.isSuccess() -> GateReply.Delivered(response.bodyAsBytes(), response.headers[HttpHeaders.ETag])
            else -> GateReply.Unavailable
        }
    }.getOrNull() ?: GateReply.Unavailable
}
