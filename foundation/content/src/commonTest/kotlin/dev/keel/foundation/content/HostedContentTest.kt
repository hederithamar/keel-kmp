package dev.keel.foundation.content

import dev.keel.foundation.common.AppConfig
import com.russhwolf.settings.MapSettings
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

class HostedContentTest {
    private val requests = mutableListOf<String>()
    private var manifest = """{"files":{"screens/home.json":"a1","data/c.json":"b1"}}"""
    private var bodies = mutableMapOf("screens/home.json" to "home v1", "data/c.json" to "dir v1", "extra.json" to "x")
    private var offline = false

    private fun content(settings: MapSettings = MapSettings()) = ManifestHostedContent(
        AppConfig(layoutsBaseUrl = "https://h.test/"),
        settings,
    ) {
        HttpClient(MockEngine { request ->
            val path = request.url.encodedPath.removePrefix("/")
            requests += path
            when {
                offline -> respondError(HttpStatusCode.ServiceUnavailable)
                path == "manifest.json" -> {
                    val tag = "\"" + manifest.hashCode() + "\""
                    if (request.headers[HttpHeaders.IfNoneMatch] == tag) respond("", HttpStatusCode.NotModified)
                    else respond(manifest, headers = headersOf(HttpHeaders.ETag, tag))
                }
                path in bodies -> respond(bodies.getValue(path))
                else -> respondError(HttpStatusCode.NotFound)
            }
        }) { expectSuccess = true }
    }

    @Test
    fun aFileIsDownloadedAsBytesWithoutSavingIt() = runTest {
        val c = content()
        assertEquals("x", c.bytes("extra.json")?.decodeToString())
        assertEquals(null, c.bytes("missing.pdf"))
        offline = true
        assertEquals(null, c.bytes("extra.json"))
        assertEquals(null, c.cached("extra.json"))
    }

    @Test
    fun unchangedFilesAreServedWithoutAskingAgain() = runTest {
        val c = content()
        assertEquals("home v1", c.get("screens/home.json"))
        assertEquals("home v1", c.get("screens/home.json"))
        assertEquals("home v1", c.get("screens/home.json"))
        // One manifest and one download, not three.
        assertEquals(listOf("manifest.json", "screens/home.json"), requests)
    }

    @Test
    fun aNewDeployDownloadsOnlyWhatChangedAndAnnouncesIt() = runTest {
        val settings = MapSettings()
        val c = content(settings)
        c.get("screens/home.json")
        c.get("data/c.json")
        requests.clear()
        manifest = """{"files":{"screens/home.json":"a2","data/c.json":"b1"}}"""
        bodies["screens/home.json"] = "home v2"
        val changed = async { c.changes.first() }
        yield()
        c.sync(force = true)
        assertEquals(setOf("screens/home.json"), changed.await())
        assertEquals("home v2", c.get("screens/home.json"))
        assertEquals("dir v1", c.get("data/c.json"))
        assertEquals(listOf("manifest.json", "screens/home.json"), requests)
    }

    @Test
    fun withoutNetworkTheLastCopyIsUsed() = runTest {
        val settings = MapSettings()
        content(settings).get("screens/home.json")
        // Another run of the app, with no network and a manifest that says it changed.
        settings.putString("content.hash.screens/home.json", "old")
        offline = true
        val c = content(settings)
        assertEquals("home v1", c.get("screens/home.json"))
        assertEquals("home v1", c.cached("screens/home.json"))
    }

    @Test
    fun onTheNextLaunchTheSavedCopyIsServedAtOnceAndTheCheckRunsBehind() = runTest {
        val settings = MapSettings()
        content(settings).get("screens/home.json")
        // Another run of the app: meanwhile a change was published.
        manifest = """{"files":{"screens/home.json":"a2","data/c.json":"b1"}}"""
        bodies["screens/home.json"] = "home v2"
        requests.clear()
        val c = content(settings).apply { background = backgroundScope }
        val changed = async { c.changes.first() }
        yield()
        // What is saved, without waiting for the network.
        assertEquals("home v1", c.get("screens/home.json"))
        assertTrue(requests.isEmpty())
        // The check runs in the background, announces the change, and the next get brings the new content.
        assertEquals(setOf("screens/home.json"), changed.await())
        assertEquals("home v2", c.get("screens/home.json"))
        assertEquals(listOf("manifest.json", "screens/home.json"), requests)
    }

    @Test
    fun anUnchangedManifestIsNotDownloadedAgain() = runTest {
        val settings = MapSettings()
        content(settings).sync(force = true)
        // Another run: the manifest did not change, Hosting answers 304 and the saved copy stays.
        val c = content(settings)
        c.sync(force = true)
        assertEquals("home v1", c.get("screens/home.json"))
        manifest = """{"files":{"screens/home.json":"a2","data/c.json":"b1"}}"""
        bodies["screens/home.json"] = "home v2"
        c.sync(force = true)
        assertEquals("home v2", c.get("screens/home.json"))
    }

    @Test
    fun observeGivesTheSavedCopyThenEachNewVersion() = runTest {
        val settings = MapSettings()
        content(settings).get("screens/home.json")
        val c = content(settings).apply { background = backgroundScope }
        val seen = mutableListOf<String?>()
        val watch = launch { c.observe("screens/home.json").take(2).toList(seen) }
        testScheduler.advanceUntilIdle()
        assertEquals(listOf<String?>("home v1"), seen)
        manifest = """{"files":{"screens/home.json":"a2","data/c.json":"b1"}}"""
        bodies["screens/home.json"] = "home v2"
        c.sync(force = true)
        watch.join()
        assertEquals(listOf<String?>("home v1", "home v2"), seen)
    }

    @Test
    fun filesOutsideTheManifestUseATimeLimit() = runTest {
        val c = content()
        assertEquals("x", c.get("extra.json"))
        assertEquals("x", c.get("extra.json"))
        assertTrue(requests.count { it == "extra.json" } == 1)
    }

    @Test
    fun contentForANewerAppStaysOnTheCopyThisAppHas() = runTest {
        val c = content().apply { appVersion = "1.0.0" }
        assertEquals("home v1", c.get("screens/home.json"))
        requests.clear()
        // A screen that requires 1.1 is published: this app (1.0.0) does not download it or get told it changed.
        manifest = """{"files":{"screens/home.json":"a2","data/c.json":"b1"},"minApp":{"screens/home.json":"1.1.0"}}"""
        bodies["screens/home.json"] = "home v2"
        val changed = mutableListOf<Set<String>>()
        val watch = async { c.changes.collect { changed += it } }
        yield()
        c.sync(force = true)
        assertEquals("home v1", c.get("screens/home.json"))
        assertEquals(listOf("manifest.json"), requests)
        assertTrue(changed.isEmpty())
        watch.cancel()
        // With no saved copy, nothing: whoever shows it uses the bundled one.
        assertEquals(null, content().apply { appVersion = "1.0.0" }.get("screens/home.json"))
        // 1.1 does download it.
        assertEquals("home v2", content().apply { appVersion = "1.1.0" }.get("screens/home.json"))
    }

    @Test
    fun aCopyFromAnOlderBuildDoesNotBeatTheBundledOne() = runTest {
        val settings = MapSettings()
        // Build 5 downloaded home; then one that requires 1.1 is published.
        val old = content(settings).apply { appVersion = "1.0.0"; appBuild = 5 }
        assertEquals("home v1", old.get("screens/home.json"))
        manifest = """{"files":{"screens/home.json":"a2","data/c.json":"b1"},"minApp":{"screens/home.json":"1.1.0"}}"""
        bodies["screens/home.json"] = "home v2"
        old.sync(force = true)
        // The same build keeps its copy.
        assertEquals("home v1", old.get("screens/home.json"))
        // A newer build (still 1.0.0) does not: its bundle is newer than that copy.
        assertEquals(null, content(settings).apply { appVersion = "1.0.0"; appBuild = 6 }.get("screens/home.json"))
    }

    @Test
    fun theReleaseComesFromTheManifest() = runTest {
        manifest = """{"release":"2026.11.26.1","files":{"screens/home.json":"a1"}}"""
        val c = content()
        assertEquals(null, c.release)
        c.sync(force = true)
        assertEquals("2026.11.26.1", c.release)
    }
}
