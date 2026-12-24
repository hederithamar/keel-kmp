package dev.keel.foundation.onboarding.tips

import dev.keel.foundation.common.SpanishCalendar
import dev.keel.foundation.common.Texts
import dev.keel.foundation.content.HostedAppUpdates
import dev.keel.foundation.content.HostedContent
import dev.keel.foundation.domain.AnalyticsTracker
import dev.keel.foundation.domain.RetiredContent
import dev.keel.foundation.domain.SectionLocks
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.model.SectionLock
import dev.keel.foundation.model.User
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TipsTest {
    private val catalogJson = """
        { "schemaVersion": 1,
          "tour": [
            { "anchor": "section:para-hoy", "title": "Para hoy", "text": "Lo de hoy." },
            { "anchor": "home:search", "title": "Busca", "text": "Lo que sea." } ],
          "news": [
            { "id": "nombre", "title": "Cambia tu nombre", "text": "En Perfil.", "action": "profile/name", "from": "2026-11-27", "until": "2027-01-31" },
            { "id": "programa", "title": "Agenda una cita", "text": "En 4 pasos.", "audience": "staff", "from": "2026-11-20" },
            { "id": "futura", "title": "Aún no", "text": "…", "from": "2026-12-15" },
            { "id": "vencida", "title": "Ya pasó", "text": "…", "until": "2026-11-01" },
            { "id": "solo-ios", "title": "Solo iPhone", "text": "…", "platforms": ["ios"] },
            { "id": "app-nueva", "title": "Versión nueva", "text": "…", "sinceVersion": "2.0.0" },
            { "id": "rara", "title": "Función rara", "text": "…", "audience": "astronauta" },
            { "id": "urgente", "title": "Cambio importante", "text": "Léelo.", "important": true, "audience": "owner", "from": "2026-11-25" } ] }
    """.trimIndent()

    private class FakeContent(var body: String?) : HostedContent {
        override val changes = MutableSharedFlow<Set<String>>()
        override fun cached(path: String) = body
        override suspend fun get(path: String) = body
        override suspend fun sync(force: Boolean) = Unit
    }

    private val events = mutableListOf<Pair<String, Map<String, String>>>()
    private val analytics = object : AnalyticsTracker {
        override fun track(event: String, params: Map<String, String>) { events += event to params }
    }
    private val user = MutableStateFlow<User?>(User("u1", "Ana", "ana@keel.dev"))
    private val session = object : SessionRepository { override val currentUser = user }
    private val settings = MapSettings()
    private var roles = emptySet<String>()
    private val content = FakeContent(catalogJson)

    private var retired = emptySet<String>()
    private val locks = SectionLocks()

    private fun tips() = HostedTips(content, settings, session, setOf(object : TipsAudience {
        override suspend fun audiences() = roles
    }), analytics, object : RetiredContent {
        override suspend fun retired() = this@TipsTest.retired
    }, locks).apply {
        appVersion = "0.1.0"
        platform = "android"
        // November 27, 2026, noon in the app's time zone.
        now = { (HostedAppUpdates.epochDay("2026-11-27")!! * 86_400_000L) + 18 * 3_600_000L }
    }

    @Test
    fun onlyWhatAppliesHereAndNowToThisPerson() {
        val catalog = TipsCatalog.parse(catalogJson)!!
        val today = HostedAppUpdates.epochDay("2026-11-27")!!
        val all = TipsPlanner.eligible(catalog, "android", "0.1.0", today, emptySet()).map { it.id }
        assertEquals(listOf("nombre"), all)
        val director = TipsPlanner.eligible(catalog, "android", "0.1.0", today, setOf("staff")).map { it.id }
        assertEquals(listOf("programa", "nombre"), director) // the oldest first
        assertEquals(listOf("solo-ios", "nombre"), TipsPlanner.eligible(catalog, "ios", "0.1.0", today, emptySet()).map { it.id }.sortedDescending())
    }

    @Test
    fun whenOpeningTheAppNoWhatsNewItemAppearsOnlyTheNotice() = runTest {
        roles = setOf("staff")
        val first = tips()
        assertNull(first.forHome()) // on opening: nothing on top
        assertNull(first.forHome(returning = true)) // nor on returning: none is important
        val notice = assertNotNull(first.notice())
        assertEquals(2, notice.count)
        assertEquals("nombre", notice.first.id) // the newest

        first.showNews("programa")
        assertEquals("programa", assertIs<HomeTip.Novelty>(first.requested.value).news.id)
        first.newsClosed("programa", opened = true)
        assertEquals(1, assertNotNull(tips().notice()).count)
    }

    @Test
    fun closingTheNoticeRemovesItUntilAnotherArrives() = runTest {
        roles = setOf("staff")
        tips().dismissNotice()
        assertNull(tips().notice())
        roles = setOf("staff", "owner") // "urgente" arrives: the notice returns
        assertEquals(3, assertNotNull(tips().notice()).count)
    }

    @Test
    fun anImportantOneAppearsByItselfOnReturningOncePerWeek() = runTest {
        roles = setOf("owner")
        val first = tips()
        assertNull(first.forHome()) // on opening the app, no
        val tip = assertIs<HomeTip.Novelty>(first.forHome(returning = true))
        assertEquals("urgente", tip.news.id)
        assertNull(first.forHome(returning = true)) // one per opening
        settings.remove("tips.seen.u1")
        assertNull(tips().forHome(returning = true)) // the same week: no more
    }

    @Test
    fun aNewAccountGetsTheTourAndThenNothingOldIsNew() = runTest {
        val first = tips()
        first.startTour()
        val tour = assertIs<HomeTip.Tour>(first.forHome())
        assertEquals(listOf("section:para-hoy", "home:search"), tour.steps.map { it.anchor })
        first.tourFinished(skipped = true, shown = 1)

        assertNull(tips().forHome()) // "nombre" already existed: it is not new to this account
        assertEquals("tour" to mapOf("result" to "skipped", "steps" to "1"), events.last())
    }

    @Test
    fun seenIdsArePrunedWhenTheyLeaveTheCatalog() = runTest {
        tips().markSeen(listOf("nombre", "ya-no-existe"))
        tips().forHome()
        assertEquals("nombre", settings.getStringOrNull("tips.seen.u1"))
    }

    @Test
    fun whatsNewIsNewestFirstWithTheUnseenDot() = runTest {
        roles = setOf("staff")
        tips().markSeen(listOf("programa"))
        val items = tips().whatsNew()
        assertEquals(listOf("nombre" to true, "programa" to false), items.map { it.news.id to it.unseen })
        assertEquals(Texts.Onboarding.shortDate(SpanishCalendar.MONTHS_SHORT[10].uppercase(), 27), items.first().news.dateLabel)
    }

    @Test
    fun withoutCatalogOrSessionNothingShows() = runTest {
        content.body = null
        assertNull(tips().forHome())
        content.body = """{ "schemaVersion": 9, "news": [] }"""
        assertNull(tips().forHome())
        content.body = catalogJson
        user.value = null
        assertNull(tips().forHome())
        assertTrue(tips().whatsNew().isEmpty())
    }

    @Test
    fun whatWasRetiredFromTheBoardIsNotAnnouncedNorShownInWhatsNew() = runTest {
        assertTrue(tips().whatsNew().any { it.news.id == "nombre" })
        retired = setOf("news~nombre")
        assertTrue(tips().whatsNew().none { it.news.id == "nombre" })
    }

    @Test
    fun newsAboutSomethingHiddenIsNotAnnounced() = runTest {
        val tips = tips()
        assertEquals("nombre", tips.notice()?.first?.id)
        locks.set(mapOf("profile/name" to SectionLock("profile/name", "Your name", "", hidden = true)))
        assertNull(tips.notice())
        assertTrue(tips.whatsNew().none { it.news.id == "nombre" })
        // Shown again it comes back; with a lock it is not removed.
        locks.set(mapOf("profile/name" to SectionLock("profile/name", "Your name", "")))
        assertEquals("nombre", tips.notice()?.first?.id)
    }
}
