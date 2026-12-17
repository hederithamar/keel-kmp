package dev.keel.foundation.content

import dev.keel.foundation.common.AppIdentity
import dev.keel.foundation.common.SpanishCalendar
import dev.keel.foundation.common.AppTime
import dev.keel.foundation.common.CivilDate
import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.attempt
import kotlinx.coroutines.flow.drop
import dev.keel.foundation.domain.AppDay
import dev.keel.foundation.common.AppVersion
import dev.keel.foundation.common.DebugOverrides
import com.russhwolf.settings.Settings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Whether this app version is still supported, according to `config/app.json` in Hosting (changed by publishing that
 * file, with no new release):
 *
 * ```json
 * { "schemaVersion": 1, "minSupported": "1.0.0", "latest": "1.1.0", "latestBy": { "android": "1.2.0" },
 *   "upcoming": { "minSupported": "1.1.0", "from": "2026-12-15", "message": "Optional text" },
 *   "message": "Optional text for the update screen",
 *   "stores": { "android": "https://play.google.com/…", "ios": "https://apps.apple.com/…" } }
 * ```
 *
 * - Older than `minSupported`: [AppUpdateState.Required], the app asks to update and does not let the person continue
 *   (a serious bug or a backend change this version no longer understands).
 * - Older than `upcoming.minSupported`: [AppUpdateState.Upcoming] until the `from` date (a screen with "Later", once a
 *   day) and from that day on [AppUpdateState.Required], with no new publish. The date counts at midnight in the app's
 *   time zone ([AppTime]), using the phone's clock.
 * - Older than `latest`: [AppUpdateState.Available], a notice that can be dismissed (once per new version).
 *   `latestBy` gives it per platform (since 1.3): a version that shipped first in one store is announced only there,
 *   and a platform that is not listed uses `latest`. Apps from before 1.3 only read `latest`.
 *
 * A badly written version does not count: it never blocks because of a typo. With no network, the last saved value
 * is used.
 */
interface AppUpdates {
    val state: StateFlow<AppUpdateState>

    /** Reads the configuration again (at startup, after checking the manifest). */
    suspend fun refresh()

    /**
     * "Not now" on the new-version notice (it does not come back until there is a newer one) or "Later" on the deadline
     * one (it comes back the next day).
     */
    fun dismiss()
}

sealed interface AppUpdateState {
    data object UpToDate : AppUpdateState

    /** [storeUrl]: where to update on this platform (null = tell the person to look for it in their store). */
    data class Required(val message: String?, val storeUrl: String?) : AppUpdateState

    /** Becomes mandatory on [deadline] ("15 de diciembre"); [daysLeft] days remain (1 = tomorrow). */
    data class Upcoming(val deadline: String, val daysLeft: Int, val message: String?, val storeUrl: String?) : AppUpdateState

    data class Available(val latest: String, val storeUrl: String?) : AppUpdateState
}

@Serializable
internal data class AppUpdateConfig(
    val schemaVersion: Int = 1,
    val minSupported: String? = null,
    val latest: String? = null,
    /** `latest` per platform ("android", "ios", "desktop"); a platform that is missing uses [latest]. */
    val latestBy: Map<String, String> = emptyMap(),
    val message: String? = null,
    val stores: Map<String, String> = emptyMap(),
    val upcoming: UpcomingRequirement? = null,
)

/** The minimum version that becomes mandatory from [from] ("YYYY-MM-DD"). */
@Serializable
internal data class UpcomingRequirement(val minSupported: String, val from: String, val message: String? = null)

/** "android", "ios" or "desktop": the `stores` key for this platform. */
internal expect val storeKey: String

/** "android", "ios" or "desktop": this app's platform, as the Hosting files name it. */
val contentPlatform: String get() = storeKey

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<AppUpdates>())
class HostedAppUpdates(
    private val content: HostedContent,
    private val settings: Settings,
) : AppUpdates {
    /** This app's version (tests set another). */
    internal var appVersion: String = AppVersion.name

    /** Now, in milliseconds (tests set another date). */
    internal var now: () -> Long = { kotlin.time.Clock.System.now().toEpochMilliseconds() }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(evaluate(content.cached(PATH)))
    override val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    init {
        // If another configuration is published while the app is open, it is picked up at the next manifest check.
        scope.launch { content.changes.collect { if (PATH in it) refresh() } }
        // An update deadline can pass while the app is open: it is evaluated again when the day changes.
        scope.launch { AppDay.day.drop(1).collect { _state.value = evaluate(content.cached(PATH)) } }
    }

    override suspend fun refresh() {
        _state.value = evaluate(content.get(PATH))
    }

    override fun dismiss() {
        when (val current = _state.value) {
            is AppUpdateState.Available -> settings.putString(KEY_DISMISSED, current.latest)
            is AppUpdateState.Upcoming -> settings.putLong(KEY_SNOOZED_DAY, appDay(now()))
            else -> return
        }
        _state.value = AppUpdateState.UpToDate
    }

    internal fun evaluate(raw: String?): AppUpdateState {
        val config = raw?.let { attempt { json.decodeFromString(AppUpdateConfig.serializer(), it) }.getOrNull() }
            ?.takeIf { it.schemaVersion <= SCHEMA }
            ?: return AppUpdateState.UpToDate
        val store = config.stores[storeKey] ?: DEFAULT_STORES[storeKey]
        // In debug, a test minimum version (DebugOverrides) overrides the server's.
        val min = (DebugOverrides.minSupported ?: config.minSupported)?.takeIf(::isVersion)
        if (min != null && !AppVersion.isAtLeast(appVersion, min)) return AppUpdateState.Required(config.message, store)
        config.upcoming?.let { up ->
            val deadline = epochDay(up.from) ?: return@let
            if (!isVersion(up.minSupported) || AppVersion.isAtLeast(appVersion, up.minSupported)) return@let
            val today = appDay(now())
            if (today >= deadline) return AppUpdateState.Required(up.message ?: config.message, store)
            if (settings.getLong(KEY_SNOOZED_DAY, Long.MIN_VALUE) == today) return AppUpdateState.UpToDate
            return AppUpdateState.Upcoming(spanishDate(up.from), (deadline - today).toInt(), up.message, store)
        }
        val latest = (config.latestBy[storeKey] ?: config.latest)?.takeIf(::isVersion)
        if (latest != null && !AppVersion.isAtLeast(appVersion, latest) && settings.getStringOrNull(KEY_DISMISSED) != latest) {
            return AppUpdateState.Available(latest, store)
        }
        return AppUpdateState.UpToDate
    }

    private fun isVersion(value: String) = VERSION.matches(value.trim())

    /** The day (days since 1970-01-01) in the app's time zone ([AppTime]). */
    private fun appDay(millis: Long): Long = Companion.appDay(millis)

    companion object {
        const val PATH = "config/app.json"
        private const val SCHEMA = 1
        private const val KEY_DISMISSED = "update.dismissed"
        private const val KEY_SNOOZED_DAY = "update.snoozedDay"

        /**
         * "2026-12-15" → days since 1970-01-01 (null if it is not a valid date). What's new
         * (`foundation/onboarding`) uses it too.
         */
        fun epochDay(date: String): Long? {
            val m = Regex("""(\d{4})-(\d{2})-(\d{2})""").matchEntire(date.trim()) ?: return null
            val (yy, mm, dd) = m.destructured.toList().map { it.toLong() }
            if (mm !in 1..12 || dd !in 1..31) return null
            return CivilDate.epochDay(yy.toInt(), mm.toInt(), dd.toInt())
        }

        /** The day (days since 1970-01-01) in the app's time zone ([AppTime]). */
        fun appDay(millis: Long): Long = AppTime.dayOfMillis(millis)

        /** "2026-12-15" → "15 de diciembre" ("December 15" in English). */
        internal fun spanishDate(date: String): String {
            val (_, mm, dd) = date.trim().split("-").map { it.toInt() }
            return Texts.Design.Calendar.dayAndMonth(SpanishCalendar.MONTHS[mm - 1], dd)
        }
        private val VERSION = Regex("""\d+(\.\d+){0,2}""")
        private val DEFAULT_STORES = mapOf("android" to "https://play.google.com/store/apps/details?id=${AppIdentity.ID}")
        private val json = Json { ignoreUnknownKeys = true }
    }
}
