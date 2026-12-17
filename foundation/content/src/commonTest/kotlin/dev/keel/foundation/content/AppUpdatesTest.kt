package dev.keel.foundation.content

import com.russhwolf.settings.MapSettings
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.common.AppLanguage
import dev.keel.foundation.common.AppTime
import dev.keel.foundation.common.Texts
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The server's versions file: when an update is required and when it is only suggested. */
class AppUpdatesTest {
    // The texts it compares come out in the app's language: fixed, so the result does not depend on the device's.
    @BeforeTest fun english() { AppLanguage.chosen = "en" }
    @AfterTest fun reset() { AppLanguage.chosen = null }

    private val settings = MapSettings()
    private val content = ManifestHostedContent(AppConfig(layoutsBaseUrl = "https://h.test/"), settings) {
        HttpClient(MockEngine { respondError(HttpStatusCode.NotFound) }) { expectSuccess = true }
    }

    private fun updates(version: String) = HostedAppUpdates(content, settings).apply { appVersion = version }

    private val config = """{"minSupported":"1.0.0","latest":"1.2.0","message":"Hay un cambio importante",
        "stores":{"android":"https://keel.test/descargar","ios":"https://keel.test/descargar","desktop":"https://keel.test/descargar"}}"""

    @Test
    fun olderThanTheMinimumMustUpdate() {
        val state = updates("0.9.3").evaluate(config)
        assertEquals(AppUpdateState.Required("Hay un cambio importante", "https://keel.test/descargar"), state)
    }

    @Test
    fun olderThanTheLatestOnlyGetsANoticeThatCanBeDismissedOnce() {
        val updates = updates("1.1.0")
        assertIs<AppUpdateState.Available>(updates.evaluate(config))
        settings.putString("update.dismissed", "1.2.0")
        assertEquals(AppUpdateState.UpToDate, updates.evaluate(config))
        // An even newer version notifies again.
        assertIs<AppUpdateState.Available>(updates.evaluate(config.replace("1.2.0", "1.3.0")))
    }

    @Test
    fun theLatestVersionIsUpToDate() {
        assertEquals(AppUpdateState.UpToDate, updates("1.2.0").evaluate(config))
    }

    @Test
    fun aVersionOutInAnotherStoreOnlyIsNotAnnouncedHere() {
        // 1.3.0 shipped in another store: here it keeps using the shared `latest`, which does not notify.
        val other = if (storeKey == "android") "ios" else "android"
        val elsewhere = """{"latest":"1.2.0","latestBy":{"$other":"1.3.0"}}"""
        assertEquals(AppUpdateState.UpToDate, updates("1.2.0").evaluate(elsewhere))
        // Now in this platform's store: it notifies, even if `latest` is still the previous one.
        val here = """{"latest":"1.2.0","latestBy":{"$other":"1.3.0","$storeKey":"1.3.0"}}"""
        assertEquals("1.3.0", assertIs<AppUpdateState.Available>(updates("1.2.0").evaluate(here)).latest)
        // A typo in this platform's entry does not notify about anything.
        assertEquals(AppUpdateState.UpToDate, updates("1.2.0").evaluate("""{"latest":"1.2.0","latestBy":{"$storeKey":"1,3"}}"""))
    }

    @Test
    fun aTypoNeverBlocks() {
        assertEquals(AppUpdateState.UpToDate, updates("0.1.0").evaluate("""{"minSupported":"uno","latest":"1,2"}"""))
        assertEquals(AppUpdateState.UpToDate, updates("0.1.0").evaluate("no es json"))
        assertEquals(AppUpdateState.UpToDate, updates("0.1.0").evaluate("""{"schemaVersion":2,"minSupported":"9.0.0"}"""))
        assertEquals(AppUpdateState.UpToDate, updates("0.1.0").evaluate(null))
    }

    // December 15, 2026 is the deadline; "today" at 12:00 in the app's time zone ([AppTime]).
    private val upcoming = """{"minSupported":"1.0.0","upcoming":{"minSupported":"1.1.0","from":"2026-12-15"}}"""
    private fun noonInAppTime(date: String) = AppTime.startOfDay(HostedAppUpdates.epochDay(date)!!) * 1_000L + 12 * 3_600_000L

    @Test
    fun beforeTheDeadlineItCanWaitAndAfterItIsRequired() {
        val updates = updates("1.0.0").apply { now = { noonInAppTime("2026-12-12") } }
        assertEquals(AppUpdateState.Upcoming("December 15", 3, null, null), updates.evaluate(upcoming))
        updates.now = { noonInAppTime("2026-12-15") }
        assertIs<AppUpdateState.Required>(updates.evaluate(upcoming))
        // 1.1 no longer sees anything.
        assertEquals(AppUpdateState.UpToDate, updates("1.1.0").apply { now = { noonInAppTime("2026-12-12") } }.evaluate(upcoming))
    }

    @Test
    fun laterHidesItUntilTomorrow() = kotlinx.coroutines.test.runTest {
        val updates = updates("1.0.0").apply { now = { noonInAppTime("2026-12-12") } }
        // What gets dismissed is what is on screen: refresh() puts it there from what is saved.
        settings.putString("content.body.config/app.json", upcoming)
        updates.refresh()
        updates.dismiss()
        assertEquals(AppUpdateState.UpToDate, updates.evaluate(upcoming))
        updates.now = { noonInAppTime("2026-12-13") }
        assertIs<AppUpdateState.Upcoming>(updates.evaluate(upcoming))
    }

    @Test
    fun datesAreReadAsCalendarDays() {
        assertEquals(0L, HostedAppUpdates.epochDay("1970-01-01"))
        assertEquals(20_437L, HostedAppUpdates.epochDay("2025-12-15"))
        assertEquals(null, HostedAppUpdates.epochDay("15/12/2026"))
        assertEquals(Texts.Design.Calendar.dayAndMonth(Texts.Design.Calendar.january, 1), HostedAppUpdates.spanishDate("2027-01-01"))
    }
}
