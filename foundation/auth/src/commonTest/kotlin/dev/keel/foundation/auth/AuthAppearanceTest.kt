package dev.keel.foundation.auth

import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.content.ManifestHostedContent
import dev.keel.foundation.designsystem.token.ColorValue
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AuthAppearanceTest {

    private val remote = """{"schemaVersion":1,"campaign":{"eyebrow":"Anniversary","title":"Ten years","color":"#101820"},"new":1}"""

    @Test
    fun parsesAndToleratesUnknownFields() {
        val appearance = AuthAppearanceParser.parse(remote)
        assertEquals("Ten years", appearance?.campaign?.title)
        assertEquals(ColorValue(0xFF101820), appearance?.campaign?.color)
        // With no campaign published, there is none.
        assertNull(AuthAppearanceParser.parse("{}")?.campaign)
    }

    @Test
    fun newerSchemaOrInvalidJsonIsIgnored() {
        assertNull(AuthAppearanceParser.parse("""{"schemaVersion":2}"""))
        assertNull(AuthAppearanceParser.parse("not json"))
    }

    private fun repository(settings: MapSettings, status: HttpStatusCode = HttpStatusCode.OK, urls: MutableList<String> = mutableListOf()) =
        AuthAppearanceRepository(
            ManifestHostedContent(
                config = AppConfig(firebaseApiKey = null, layoutsBaseUrl = "https://keel.web.app/"),
                settings = settings,
                httpClient = {
                    HttpClient(MockEngine { request ->
                        urls += request.url.toString()
                        when {
                            status != HttpStatusCode.OK -> respondError(status)
                            request.url.encodedPath.endsWith("manifest.json") -> respond("""{"files":{"config/auth.json":"a1"}}""")
                            else -> respond(remote)
                        }
                    }) { expectSuccess = true }
                },
            ),
        )

    @Test
    fun refreshFetchesConfigAndKeepsItForTheNextLaunch() = runTest {
        val settings = MapSettings()
        val urls = mutableListOf<String>()
        val first = repository(settings, urls = urls)
        assertNull(first.appearance.value.campaign?.title)

        first.refresh()

        assertEquals(listOf("https://keel.web.app/manifest.json", "https://keel.web.app/config/auth.json"), urls)
        assertEquals("Ten years", first.appearance.settled().campaign?.title)
        // Next launch, without network: the saved one.
        val offline = repository(settings, status = HttpStatusCode.ServiceUnavailable)
        offline.refresh()
        assertEquals("Ten years", offline.appearance.settled().campaign?.title)
    }

    /** `appearance` is recalculated on `Dispatchers.Default`: it waits for the image to arrive (or gives up after 5 s). */
    private suspend fun StateFlow<AuthAppearance>.settled(): AuthAppearance = withContext(Dispatchers.Default) {
        withTimeoutOrNull(5_000) { first { it.campaign?.title != null } } ?: value
    }
}
