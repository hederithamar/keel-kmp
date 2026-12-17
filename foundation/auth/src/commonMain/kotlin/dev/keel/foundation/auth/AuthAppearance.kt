package dev.keel.foundation.auth

import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.AppIdentity

import dev.keel.foundation.common.AppTime
import dev.keel.foundation.common.CivilDate
import dev.keel.foundation.common.attempt
import kotlinx.coroutines.launch
import dev.keel.foundation.domain.AppDay
import dev.keel.foundation.content.HostedContent
import dev.keel.foundation.designsystem.token.ColorValue
import dev.keel.foundation.startup.InitContext
import dev.keel.foundation.startup.InitPhase
import dev.keel.foundation.startup.Initializer
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.time.Clock
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Duration.Companion.seconds

/**
 * How the access screens look. It comes from the server (`config/auth.json`) and if anything is missing
 * the bundled one is used:
 * ```
 * { "schemaVersion": 1, "campaign": { "title": "…", "from": "2026-03-01", "until": "2026-03-15" } }
 * ```
 * See [AuthCampaign] for each field.
 */
@Serializable
data class AuthAppearance(
    val schemaVersion: Int = SUPPORTED_SCHEMA,
    /** A seasonal campaign people see instead of today's message, between [AuthCampaign.from] and [AuthCampaign.until]. */
    val campaign: AuthCampaign? = null,
    /** What people see, already resolved (current campaign or today's message); [AuthAppearanceRepository] builds it. */
    @kotlinx.serialization.Transient val message: AuthMessage = AuthMessage.Default,
) {
    companion object {
        const val SUPPORTED_SCHEMA = 1
        val Default = AuthAppearance()
    }
}

/**
 * A campaign on the access screen (`"campaign"` in config/auth.json): eyebrow, title and subtitle over its color (top to
 * bottom, [color] → [colorDeep]). Active between [from] and [until] (YYYY-MM-DD, app time zone, inclusive); outside those
 * dates, or without them, only today's message returns.
 */
@Serializable
data class AuthCampaign(
    val eyebrow: String,
    val title: String,
    val subtitle: String? = null,
    val color: ColorValue? = null,
    val colorDeep: ColorValue? = null,
    val from: String? = null,
    val until: String? = null,
)

/** What is shown above the form. [start]/[end] null = the brand colors. */
data class AuthMessage(
    val eyebrow: String,
    val title: String,
    val subtitle: String? = null,
    val start: ColorValue? = null,
    val end: ColorValue? = null,
) {
    companion object {
        /** No message of the day and no campaign: the app name (`identity.properties`) and its tagline (`config/texts`). */
        val Default: AuthMessage get() = AuthMessage(eyebrow = AppIdentity.NAME, title = Texts.Brand.tagline)
    }
}

/**
 * Today's message for the access screen: a message that changes every day (a quote, a promotion, the fact of the day). It is public
 * content: it needs no session. The project's feature that has one contributes it (`@ContributesBinding`); without it, the
 * access screen uses [AuthMessage.Default].
 */
interface AuthTodaySource {
    /** eyebrow ("Today · Thursday 26"), text and its footer; null while there is none. */
    val today: StateFlow<Triple<String, String, String>?>
}

/** No message of the day. */
object NoAuthToday : AuthTodaySource {
    override val today: StateFlow<Triple<String, String, String>?> = MutableStateFlow(null)
}

/** The campaign if today (app time zone) falls between its dates; otherwise today's message; if there is none, the usual one. */
internal fun resolveMessage(campaign: AuthCampaign?, daily: Triple<String, String, String>?, nowMillis: Long): AuthMessage {
    val today = AppTime.dayOfMillis(nowMillis)
    val active = campaign?.takeIf { c ->
        val from = c.from?.let(::epochDayOf)
        val until = c.until?.let(::epochDayOf)
        (from == null || today >= from) && (until == null || today <= until) && (c.from != null || c.until != null)
    }
    return when {
        active != null -> AuthMessage(active.eyebrow, active.title, active.subtitle, active.color, active.colorDeep)
        daily != null -> AuthMessage(eyebrow = daily.first, title = "«${daily.second}»", subtitle = daily.third)
        else -> AuthMessage.Default
    }
}

/** "2026-03-15" → days since 1970-01-01; null if it cannot be parsed. */
internal fun epochDayOf(date: String): Long? {
    val y = date.take(4).toIntOrNull() ?: return null
    val m = date.substring(5, 7).toIntOrNull() ?: return null
    val d = date.drop(8).toIntOrNull() ?: return null
    return CivilDate.epochDay(y, m, d)
}


internal object AuthAppearanceParser {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    /** null if it cannot be parsed (invalid JSON or a newer schema): the previous one is kept. */
    fun parse(raw: String): AuthAppearance? =
        attempt { json.decodeFromString(AuthAppearance.serializer(), raw) }.getOrNull()
            ?.takeIf { it.schemaVersion <= AuthAppearance.SUPPORTED_SCHEMA }
}

/** The current appearance for the access screens. */
interface AuthAppearanceProvider {
    val appearance: StateFlow<AuthAppearance>
}

/**
 * Starts with the last good saved appearance (or the bundled one) and updates it from
 * `{layoutsBaseUrl}config/auth.json`. Without `layoutsBaseUrl`, always the bundled one.
 */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<AuthAppearanceProvider>())
class AuthAppearanceRepository(
    private val content: HostedContent,
    // Not nullable: a `Type?` parameter is a different key for DI.
    private val daily: AuthTodaySource = NoAuthToday,
) : AuthAppearanceProvider {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val raw = MutableStateFlow(content.cached(PATH)?.let(AuthAppearanceParser::parse) ?: AuthAppearance.Default)

    /** The configuration with its message resolved: the current campaign or today's message (it updates itself). */
    override val appearance: StateFlow<AuthAppearance> = combine(raw, daily.today, AppDay.day) { a, today, _ ->
        a.copy(message = resolveMessage(a.campaign, today, Clock.System.now().toEpochMilliseconds()))
    }.stateIn(scope, SharingStarted.Eagerly, raw.value.let { it.copy(message = resolveMessage(it.campaign, daily.today.value, Clock.System.now().toEpochMilliseconds())) })

    init {
        // If another appearance is published while the app is open, it is picked up on its own (the campaign is also recalculated when the day changes).
        scope.launch { content.observe(PATH).collect { text -> text?.let(AuthAppearanceParser::parse)?.let { raw.value = it } } }
    }

    /** The current one (without network, or with no published changes, the saved one; see [HostedContent]). */
    suspend fun refresh() {
        val parsed = content.get(PATH)?.let(AuthAppearanceParser::parse) ?: return
        raw.value = parsed
    }

    private companion object {
        const val PATH = "config/auth.json"
    }
}

/** Fetches it before showing sign-in. Optional and short: without network the saved one is used. */
@Inject
@ContributesIntoSet(AppScope::class, binding = binding<Initializer>())
class AuthAppearanceInitializer(private val repository: AuthAppearanceRepository) : Initializer {
    override val id = "auth-appearance"
    override val label: String get() = Texts.Auth.appearance
    override val phase = InitPhase.AppLaunch
    override val timeout = 3.seconds

    override suspend fun initialize(context: InitContext) = repository.refresh()
}
