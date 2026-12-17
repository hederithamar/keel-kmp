package dev.keel.foundation.activity

import dev.keel.foundation.common.AppTime
import dev.keel.foundation.common.CivilDate
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.model.User
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TestTimeSource
import kotlinx.coroutines.flow.MutableStateFlow

/** What counts and what does not in the activity journal. */
class ActivityTest {
    private val settings = MapSettings()
    private val user = MutableStateFlow<User?>(User("ana", "Ana", "ana@x.test"))
    private val session = object : SessionRepository {
        override val currentUser = user
    }
    /** The given [hour] (with [minute]) of that day in the app's zone, whatever it is. */
    private fun appTime(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0) =
        Instant.fromEpochSeconds(AppTime.startOfDay(CivilDate.epochDay(year, month, day)) + hour * 3_600L + minute * 60L)

    // December 6, 2026, 18:00 in the app's zone.
    private var now = appTime(2026, 12, 6, hour = 18)
    private val clock = object : Clock {
        override fun now() = now
    }
    private val time = TestTimeSource()
    private val journal = LocalActivityJournal(settings, session, clock)
    private val timer = VisitTimer(journal, time)

    // A project's rules: an article counts from 20 s up to 15 min; the daily notice, once per day.
    private val articles = ActivityRule(ARTICLE, minSeconds = 20, maxSeconds = 15 * 60).also(ActivityRules::register)
    private val daily = ActivityRule(DAILY, minSeconds = 5, maxSeconds = 15 * 60, oncePerDay = true).also(ActivityRules::register)

    private val article = ActivityItem(ARTICLE, "123")
    private val aviso = ActivityItem(DAILY, "2026-12-06")

    private fun pass(d: Duration) {
        time += d
        now += d
    }

    private fun today() = journal.month("2026-12")["2026-12-06"].orEmpty()

    @Test
    fun passingThroughAnArticleCountsNeitherItNorItsTime() {
        timer.enter("a", listOf(article))
        pass(19.seconds)
        timer.enter("b", emptyList())
        assertTrue(today().isEmpty())
    }

    @Test
    fun stayingCountsOnceWithAllItsTime() {
        timer.enter("a", listOf(article))
        pass(95.seconds)
        timer.enter("b", emptyList())
        assertEquals(ActivityTally(1, 95), today()[article])
    }

    @Test
    fun goingToTheBackgroundStopsTheTimeAndDoesNotCountTwice() {
        timer.enter("a", listOf(article))
        pass(15.seconds)
        timer.pause()
        // It had not reached the minimum yet: still nothing.
        assertTrue(today().isEmpty())
        pass(10.minutes)
        timer.enter("a", listOf(article))
        pass(10.seconds)
        timer.pause()
        assertEquals(ActivityTally(1, 25), today()[article])
        timer.enter("a", listOf(article))
        pass(5.seconds)
        timer.leave()
        assertEquals(ActivityTally(1, 30), today()[article])
    }

    @Test
    fun aForgottenPhoneDoesNotInflateTheTime() {
        timer.enter("a", listOf(article))
        pass(3.hours)
        timer.leave()
        assertEquals(ActivityTally(1, 15 * 60), today()[article])
    }

    @Test
    fun theDailyNoticeCountsOncePerDayEvenIfOpenedAgain() {
        repeat(3) { i ->
            timer.enter("v$i", listOf(aviso))
            pass(10.seconds)
            timer.leave()
        }
        assertEquals(ActivityTally(1, 30), today()[aviso])
        // Returning to an article does count every time.
        repeat(2) { i ->
            timer.enter("h$i", listOf(article))
            pass(30.seconds)
            timer.leave()
        }
        assertEquals(ActivityTally(2, 60), today()[article])
    }

    @Test
    fun eachAccountHasItsOwnJournalAndWithoutASessionNothingIsSaved() {
        journal.record(article, 30, counts = true)
        user.value = null
        journal.record(article, 30, counts = true)
        assertTrue(journal.month("2026-12").isEmpty())
        user.value = User("beto", "Beto", "beto@x.test")
        assertTrue(journal.month("2026-12").isEmpty())
        user.value = User("ana", "Ana", "ana@x.test")
        assertEquals(ActivityTally(1, 30), today()[article])
        // The keys carry the uid: forgetAccount removes them when the account is deleted.
        assertEquals(setOf("activity.ana.2026-12", "activity.dirty.ana"), settings.keys)
    }

    @Test
    fun storedDataIsReadWhenReopeningTheAppAndACorruptedMonthStartsFromZero() {
        journal.record(article, 40, counts = true)
        assertEquals(ActivityTally(1, 40), LocalActivityJournal(settings, session, clock).month("2026-12")["2026-12-06"]?.get(article))
        settings.putString("activity.ana.2026-12", "{not json")
        assertTrue(LocalActivityJournal(settings, session, clock).month("2026-12").isEmpty())
    }

    @Test
    fun theDayIsTheAppZonesDayAndEachMonthIsSeparate() {
        // December 31, 23:30 in the app's zone: half an hour before the month changes.
        now = appTime(2026, 12, 31, hour = 23, minute = 30)
        journal.record(article, 30, counts = true)
        assertEquals(setOf("2026-12-31"), journal.month("2026-12").keys)
        now += 1.hours
        journal.record(article, 30, counts = true)
        assertEquals(setOf("2027-01-01"), journal.month("2027-01").keys)
    }

    @Test
    fun theSummaryAddsUpPerKindAndReportsTheMostViewed() {
        val otro = ActivityItem(ARTICLE, "7")
        journal.record(article, 60, counts = true)
        journal.record(otro, 200, counts = true)
        now += 24.hours
        journal.record(article, 60, counts = true)
        journal.record(aviso, 10, counts = true)
        val summary = summarize(listOf(journal.month("2026-12")))
        assertEquals(ActivityTotal(count = 3, seconds = 320, days = 2, distinct = 2), summary.total(ARTICLE))
        assertEquals(listOf("123", "7"), summary.top(ARTICLE).map { it.first })
        assertEquals(setOf(ARTICLE, DAILY), summary.kinds)
    }

    @Test
    fun aRuleThatChangesIsStoredSeparately() {
        assertEquals("article", articles.key)
        assertEquals("article@2", articles.copy(minSeconds = 30, version = 2).key)
    }

    @Test
    fun whatTheProjectRegistersUsesItsRuleAndEverythingElseTheGeneralOne() {
        assertEquals(articles, ActivityRules.of(ARTICLE))
        assertTrue(ActivityRules.of(DAILY).oncePerDay)
        assertEquals(3, ActivityRules.of(ActivityRules.SCREEN).minSeconds)
        val unknown = ActivityRules.of("no-rule")
        assertEquals("no-rule", unknown.kind)
        assertEquals(5, unknown.minSeconds)
    }

    private companion object {
        const val ARTICLE = "article"
        const val DAILY = "aviso-del-dia"
    }
}
