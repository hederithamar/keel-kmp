package dev.keel.foundation.common

import kotlin.test.Test
import kotlin.test.assertEquals

class CivilDateTest {
    @Test
    fun roundTrip() {
        listOf(Triple(1970, 1, 1), Triple(2026, 11, 28), Triple(2024, 2, 29), Triple(2027, 3, 1)).forEach { (y, m, d) ->
            assertEquals(Triple(y, m, d), CivilDate.date(CivilDate.epochDay(y, m, d)))
        }
    }

    @Test
    fun weekday() {
        assertEquals(4, CivilDate.weekday(0)) // 1970-01-01, Thursday
        assertEquals(6, CivilDate.weekday(CivilDate.epochDay(2026, 11, 28))) // Saturday
    }

    @Test
    fun isoAndAppDay() {
        assertEquals("2026-12-07", CivilDate.iso(CivilDate.epochDay(2026, 12, 7)))
        assertEquals("1969-12-31", CivilDate.iso(-1))
        // One second before the app's midnight it is still the 6th; at midnight it is already the 7th.
        val midnight = AppTime.startOfDay(CivilDate.epochDay(2026, 12, 7))
        assertEquals(CivilDate.epochDay(2026, 12, 6), AppTime.day(midnight - 1))
        assertEquals(CivilDate.epochDay(2026, 12, 7), AppTime.day(midnight))
        assertEquals(0, AppTime.secondOfDay(midnight))
        assertEquals(CivilDate.epochDay(2026, 12, 7), AppTime.dayOfMillis(midnight * 1000 + 999))
        assertEquals(Texts.Design.Calendar.dayAndMonth(Texts.Design.Calendar.december, 7), SpanishCalendar.dayAndMonth(CivilDate.epochDay(2026, 12, 7)))
    }
}
