package dev.keel.foundation.common

/**
 * Calendar dates as days since 1970-01-01, independent of time zone (H. Hinnant's algorithms). It is the only
 * place with the algorithm: whoever needs a date calls it (it is not copied).
 */
object CivilDate {
    fun epochDay(year: Int, month: Int, day: Int): Long {
        val y = if (month <= 2) year - 1 else year
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val doy = (153 * (month + (if (month > 2) -3 else 9)) + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097L + doe - 719468L
    }

    /** (year, month 1-12, day). */
    fun date(epochDay: Long): Triple<Int, Int, Int> {
        val z = epochDay + 719468
        val era = (if (z >= 0) z else z - 146096) / 146097
        val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = (doy - (153 * mp + 2) / 5 + 1).toInt()
        val m = (if (mp < 10) mp + 3 else mp - 9).toInt()
        val y = (yoe + era * 400 + if (m <= 2) 1 else 0).toInt()
        return Triple(y, m, d)
    }

    /** 0 = Sunday … 6 = Saturday (1970-01-01 was a Thursday). */
    fun weekday(epochDay: Long): Int = ((epochDay + 4).mod(7L)).toInt()

    /** The day as "YYYY-MM-DD" (that is how files by date are named). */
    fun iso(epochDay: Long): String {
        val (y, m, d) = date(epochDay)
        return "$y-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
    }

    /** "YYYY-MM-DD" → days since 1970-01-01; null if it is not a date (month 1-12 and day 1-31). */
    fun epochDayOf(iso: String): Long? {
        val parts = iso.split("-").map { it.toIntOrNull() ?: return null }
        if (parts.size != 3) return null
        val (y, m, d) = parts
        if (m !in 1..12 || d !in 1..31) return null
        return epochDay(y, m, d)
    }
}

/**
 * The app's time: a single fixed zone ([utcOffsetSeconds], no daylight saving time) for everything chosen by
 * date. A day is "today" from midnight to midnight in that zone, wherever the phone is, so everyone sees the same
 * thing on the same day. The zone is part of the project identity (`identity.properties` › `app.utcOffsetHours`).
 */
object AppTime {
    const val DAY_SECONDS = 86_400L

    /** Seconds from UTC (negative to the west): −21 600 is UTC−6. The project identity sets it. */
    var utcOffsetSeconds: Long = AppIdentity.UTC_OFFSET_HOURS * 3600L

    /** The day (since 1970-01-01) in the app's zone of the instant [epochSeconds]. */
    fun day(epochSeconds: Long): Long = (epochSeconds + utcOffsetSeconds).floorDiv(DAY_SECONDS)

    /** The same, from milliseconds. */
    fun dayOfMillis(epochMillis: Long): Long = day(epochMillis.floorDiv(1000L))

    /** The seconds elapsed in the day in the app's zone (0 to 86 399). */
    fun secondOfDay(epochSeconds: Long): Long = (epochSeconds + utcOffsetSeconds).mod(DAY_SECONDS)

    /** The instant (seconds since 1970) at which [epochDay] starts in the app's zone. */
    fun startOfDay(epochDay: Long): Long = epochDay * DAY_SECONDS - utcOffsetSeconds
}

/**
 * The calendar names in the current language, as written in it (in Spanish, lowercase; month 1 =
 * index 0; Sunday = index 0). It keeps its name from when the app only spoke Spanish.
 */
object SpanishCalendar {
    val MONTHS: List<String>
        get() = Texts.Design.Calendar.run { listOf(january, february, march, april, may, june, july, august, september, october, november, december) }
    val MONTHS_SHORT: List<String>
        get() = Texts.Design.Calendar.run {
            listOf(januaryShort, februaryShort, marchShort, aprilShort, mayShort, juneShort, julyShort, augustShort, septemberShort, octoberShort, novemberShort, decemberShort)
        }
    val WEEKDAYS: List<String>
        get() = Texts.Design.Calendar.run { listOf(sunday, monday, tuesday, wednesday, thursday, friday, saturday) }

    /** "7 de diciembre" ("December 7" in English). */
    fun dayAndMonth(epochDay: Long): String {
        val (_, m, d) = CivilDate.date(epochDay)
        return Texts.Design.Calendar.dayAndMonth(MONTHS[m - 1], d)
    }

    /** "7:00 a. m.", "8:30 p. m.": the time of a reminder ([minuteOfDay] from 0 to 1439). */
    fun time(minuteOfDay: Int): String {
        val h = minuteOfDay / 60
        val m = minuteOfDay % 60
        val h12 = if (h % 12 == 0) 12 else h % 12
        return "$h12:${m.toString().padStart(2, '0')} ${if (h < 12) Texts.Design.Calendar.am else Texts.Design.Calendar.pm}"
    }
}
