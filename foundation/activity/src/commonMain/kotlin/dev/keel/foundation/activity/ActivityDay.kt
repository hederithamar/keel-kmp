package dev.keel.foundation.activity

import dev.keel.foundation.common.AppTime
import dev.keel.foundation.common.CivilDate
import dev.keel.foundation.common.DebugOverrides
import kotlin.time.Instant

/**
 * The day of an activity, in the app's zone ([AppTime], no daylight saving time), like everything the app picks by
 * date: today's content is today's wherever the phone is.
 */
internal object ActivityDay {
    /** "YYYY-MM-DD". In debug, a test date ([DebugOverrides.today]) takes precedence. */
    fun of(now: Instant): String =
        DebugOverrides.today ?: date(AppTime.day(now.epochSeconds))

    /** Days since 1970-01-01 → "YYYY-MM-DD". */
    fun date(epochDay: Long): String = CivilDate.iso(epochDay)
}

/** The current month ("YYYY-MM") in the journal's calendar: the one [ActivityJournal.month] uses. */
fun activityMonth(now: Instant): String = ActivityDay.of(now).take(7)
