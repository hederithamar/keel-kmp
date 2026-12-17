package dev.keel.foundation.activity

import dev.keel.foundation.common.attempt
import dev.keel.foundation.domain.SessionRepository
import com.russhwolf.settings.Settings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Clock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/** Something the person opened: its kind ([ActivityRules]) and which one (the screen name, the article id). */
data class ActivityItem(val kind: String, val content: String)

/** What was counted for an [ActivityItem] in a day: how many times it counted and how many seconds the person stayed. */
data class ActivityTally(val count: Int, val seconds: Long) {
    operator fun plus(other: ActivityTally) = ActivityTally(count + other.count, seconds + other.seconds)
}

/** A month of the journal: per day ("YYYY-MM-DD"), what was counted for each item. */
typealias ActivityMonth = Map<String, Map<ActivityItem, ActivityTally>>

/**
 * The person's activity journal: per-day counters of what they opened and for how long, kept **on their phone**, per
 * account, with a copy in their account ([ActivitySync]) so nothing is lost when they change phones. These are not
 * loose events (it does not grow without bound) nor analytics (nobody else sees it). Their summary ([summarize]) is
 * built from it later; a new metric is a new question over what is already stored.
 *
 * Whoever records does not decide whether it counts: [VisitTimer] does that with the rules in [ActivityRules].
 */
interface ActivityJournal {
    /**
     * Adds [seconds] to [item] for today and, if [counts], one more time (unless its rule is once per day and it has
     * already counted today). Without a session it stores nothing.
     */
    fun record(item: ActivityItem, seconds: Long, counts: Boolean)

    /** What is stored for the month "YYYY-MM" for the signed-in account; empty if there is nothing. */
    fun month(month: String): ActivityMonth
}

/** No journal: for tests and apps that do not keep one. */
object NoActivityJournal : ActivityJournal {
    override fun record(item: ActivityItem, seconds: Long, counts: Boolean) = Unit
    override fun month(month: String): ActivityMonth = emptyMap()
}

/**
 * The journal in [Settings]: one key per account and month (`activity.{uid}.{YYYY-MM}`), the same shape as the
 * account document (one per month; [ActivitySync] uploads and downloads it). When the account is deleted it goes with
 * the rest of its data (`forgetAccount` removes the keys that carry its uid). Used from the main thread.
 *
 * Format: `{"v":1,"days":{"2026-12-06":{"article|123":[2,95]}}}`: per day, "kind|which" → [count, seconds].
 */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class LocalActivityJournal(
    private val settings: Settings,
    private val session: SessionRepository,
    private val clock: Clock = Clock.System,
) : ActivityJournal {
    private var loadedKey: String? = null
    private var loaded: MutableMap<String, MutableMap<String, ActivityTally>> = mutableMapOf()

    override fun record(item: ActivityItem, seconds: Long, counts: Boolean) {
        val uid = session.currentUser.value?.id ?: return
        if (seconds <= 0 && !counts) return
        val day = ActivityDay.of(clock.now())
        val month = day.take(7)
        val days = load(uid, month)
        val rule = ActivityRules.of(item.kind)
        val entries = days.getOrPut(day) { mutableMapOf() }
        val id = "${rule.key}|${item.content}"
        val before = entries[id] ?: ActivityTally(0, 0)
        val add = if (counts && !(rule.oncePerDay && before.count > 0)) 1 else 0
        entries[id] = ActivityTally(before.count + add, before.seconds + seconds.coerceAtLeast(0))
        settings.putString(key(uid, month), encode(days))
        // Pending upload to the account (ActivitySync).
        val dirty = dirty(uid)
        if (month !in dirty) setDirty(uid, dirty + month)
    }

    override fun month(month: String): ActivityMonth {
        val uid = session.currentUser.value?.id ?: return emptyMap()
        return load(uid, month).mapValues { (_, entries) ->
            entries.entries.associate { (id, tally) ->
                ActivityItem(id.substringBefore('|'), id.substringAfter('|', "")) to tally
            }
        }
    }

    // ---------- For ActivitySync: what is stored as is, what is pending, and merging with the account's copy ----------

    /** The month as it is stored (and uploaded); null if there is nothing. */
    internal fun raw(uid: String, month: String): String? = settings.getStringOrNull(key(uid, month))

    /** The months changed on this phone that have not yet been confirmed in the account. */
    internal fun dirty(uid: String): Set<String> =
        settings.getStringOrNull("$DIRTY_KEY.$uid")?.split(',')?.filter { it.isNotEmpty() }?.toSet().orEmpty()

    internal fun setDirty(uid: String, months: Set<String>) =
        if (months.isEmpty()) settings.remove("$DIRTY_KEY.$uid") else settings.putString("$DIRTY_KEY.$uid", months.sorted().joinToString(","))

    /** Whether this phone has already pulled all the account's months (the first time it signs in here). */
    internal fun pulled(uid: String): Boolean = settings.getBooleanOrNull("$PULLED_KEY.$uid") == true

    internal fun setPulled(uid: String) = settings.putBoolean("$PULLED_KEY.$uid", true)

    /**
     * Merges the account's copy ([remote], in the [raw] format) with the phone's: for each item on each day, **the
     * larger value** is kept (not the sum). That way pulling the same data twice does not duplicate it, and if two
     * phones were used on the same day for the same thing it is undercounted, never overcounted. Returns true if the
     * phone has something the account does not (it must be uploaded).
     */
    internal fun merge(uid: String, month: String, remote: String?): Boolean {
        val theirs = decode(remote)
        val ours = load(uid, month)
        var changed = false
        for ((day, entries) in theirs) {
            val mine = ours.getOrPut(day) { mutableMapOf() }
            for ((id, t) in entries) {
                val l = mine[id]
                val merged = if (l == null) t else ActivityTally(maxOf(l.count, t.count), maxOf(l.seconds, t.seconds))
                if (merged != l) {
                    mine[id] = merged
                    changed = true
                }
            }
        }
        if (changed) settings.putString(key(uid, month), encode(ours))
        return ours.any { (day, entries) -> entries.any { (id, t) -> theirs[day]?.get(id) != t } }
    }

    private fun key(uid: String, month: String) = "activity.$uid.$month"

    private fun load(uid: String, month: String): MutableMap<String, MutableMap<String, ActivityTally>> {
        val key = key(uid, month)
        if (key != loadedKey) {
            loaded = decode(settings.getStringOrNull(key))
            loadedKey = key
        }
        return loaded
    }

    private fun encode(days: Map<String, Map<String, ActivityTally>>): String = buildJsonObject {
        put("v", JsonPrimitive(FORMAT))
        put("days", JsonObject(days.mapValues { (_, entries) ->
            JsonObject(entries.mapValues { (_, t) -> JsonArray(listOf(JsonPrimitive(t.count), JsonPrimitive(t.seconds))) })
        }))
    }.toString()

    /** A month that cannot be read (corrupted or in a format this version does not know) starts from zero. */
    private fun decode(raw: String?): MutableMap<String, MutableMap<String, ActivityTally>> = attempt {
        val root = Json.parseToJsonElement(raw ?: return mutableMapOf()).jsonObject
        if (root["v"]?.jsonPrimitive?.intOrNull != FORMAT) return mutableMapOf()
        root.getValue("days").jsonObject.mapValuesTo(mutableMapOf()) { (_, entries) ->
            entries.jsonObject.mapValuesTo(mutableMapOf()) { (_, pair) ->
                val (count, seconds) = pair.jsonArray
                ActivityTally(count.jsonPrimitive.intOrNull ?: 0, seconds.jsonPrimitive.longOrNull ?: 0)
            }
        }
    }.getOrElse { mutableMapOf() }

    private companion object {
        const val FORMAT = 1

        /** Per account: "activity.dirty.{uid}" (ends with the uid: `forgetAccount` removes it). */
        const val DIRTY_KEY = "activity.dirty"
        const val PULLED_KEY = "activity.pulled"
    }
}
