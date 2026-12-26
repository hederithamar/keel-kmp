package dev.keel.foundation.onboarding.tips

import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.attempt
import dev.keel.foundation.common.AppVersion
import dev.keel.foundation.common.SpanishCalendar
import dev.keel.foundation.content.HostedAppUpdates
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * `config/whats-new.json` in Hosting: the welcome walkthrough and the what's-new items. It is changed by publishing that file, with no
 * release.
 *
 * ```json
 * { "schemaVersion": 1,
 *   "tour": [ { "anchor": "section:para-hoy", "title": "Para hoy", "text": "…" } ],
 *   "news": [ { "id": "agenda-tu-cita", "title": "…", "text": "…", "icon": "calendar",
 *                    "action": "vertical/citas", "anchor": null, "audience": "staff",
 *                    "platforms": ["android", "ios"], "sinceVersion": "0.1.0",
 *                    "from": "2026-11-27", "until": "2027-02-27" } ] }
 * ```
 */
@Serializable
internal data class TipsCatalog(
    val schemaVersion: Int = 1,
    val tour: List<TourStepDto> = emptyList(),
    val news: List<NewsDto> = emptyList(),
) {
    companion object {
        const val PATH = "config/whats-new.json"
        const val SCHEMA = 1
        private val json = Json { ignoreUnknownKeys = true }

        /** null if it cannot be read or is a newer format than this app. */
        fun parse(raw: String?): TipsCatalog? = raw
            ?.let { attempt { json.decodeFromString(serializer(), it) }.getOrNull() }
            ?.takeIf { it.schemaVersion <= SCHEMA }
    }
}

@Serializable
internal data class TourStepDto(val anchor: String, val title: String, val text: String)

@Serializable
internal data class NewsDto(
    val id: String,
    val title: String,
    val text: String,
    val icon: String? = null,
    val action: String? = null,
    val anchor: String? = null,
    /** "all" or a role ([TipsAudience]): "owner", "staff"… */
    val audience: String = EVERYONE,
    /** Empty = all. "android", "ios", "desktop". */
    val platforms: List<String> = emptyList(),
    val sinceVersion: String? = null,
    /** "YYYY-MM-DD": from when to when it is shown (inclusive). */
    val from: String? = null,
    val until: String? = null,
    /** Up to 3 short steps, when there is something to do ("Elige el día y la hora"). */
    val steps: List<String> = emptyList(),
    /** The main button's text, with a verb ("Agendar una cita"); without it, "Verlo". */
    val button: String? = null,
    /**
         * It changes what the person does today: it may open by itself when returning to home, at most once a week. The others only
         * appear in the «Lo nuevo» notice and in Lo nuevo en Keel.
         */
    val important: Boolean = false,
) {
    companion object {
        const val EVERYONE = "all"
    }
}

/**
 * `config/new-content.json`: the new content, which the server builds on every publish. It only appears in Profile › Lo nuevo en Keel, never on home.
 */
@Serializable
internal data class ContentCatalog(val schemaVersion: Int = 1, val contenido: List<ContentDto> = emptyList()) {
    companion object {
        const val PATH = "config/new-content.json"

        /** One piece per content: nobody hears about what they may not see. */
        const val PIECES = "pieces/new-content/"
        private val json = Json { ignoreUnknownKeys = true }

        fun parse(raw: String?): ContentCatalog? = raw
            ?.let { attempt { json.decodeFromString(serializer(), it) }.getOrNull() }
            ?.takeIf { it.schemaVersion <= TipsCatalog.SCHEMA }
    }
}

@Serializable
internal data class ContentDto(
    val id: String,
    val title: String,
    val line: String = "",
    val icon: String? = null,
    val action: String? = null,
    val from: String? = null,
    val until: String? = null,
)

/** A walkthrough mark over the home element [anchor] (`Modifier.tipAnchor`). */
data class TourStep(val anchor: String, val title: String, val text: String)

/** A new feature (announced: sheet or mark) or new content (only in the list). */
enum class NewsKind { Feature, Content }

/**
 * A what's-new item: [action] opens it; with [anchor] it is marked in place on home, without it it appears as a sheet (only
 * features: new content never appears on home).
 */
data class News(
    val id: String,
    val title: String,
    val text: String,
    val icon: String?,
    val action: String?,
    val anchor: String?,
    /** "27 NOV" for Lo nuevo en Keel; null if it has no date. */
    val dateLabel: String?,
    val kind: NewsKind = NewsKind.Feature,
    /** "YYYY-MM-DD" since when it is new (to group by week and month). */
    val date: String? = null,
    val steps: List<String> = emptyList(),
    /** The main button's text ("Agendar una cita"). */
    val button: String? = null,
)

/** What is due on home: the full walkthrough or a what's-new item (an important one, or the one they tapped in the notice). */
sealed interface HomeTip {
    data class Tour(val steps: List<TourStep>) : HomeTip
    /** [more] = how many more what's-new items they have not seen ("Hay 2 novedades más"); 0 when they opened it from the notice. */
    data class Novelty(val news: News, val more: Int = 0) : HomeTip
}

/** A what's-new item in Profile › Lo nuevo en Keel: [unseen] carries the dot. */
data class WhatsNewItem(val news: News, val unseen: Boolean)

/** A group in Lo nuevo en Keel: «Esta semana» or a month ("Noviembre"), with its features and its content. */
data class WhatsNewGroup(val label: String, val features: List<WhatsNewItem>, val content: List<WhatsNewItem>)

/**
 * Groups what is new (already from newest to oldest): what is from the last 7 days in «Esta semana»; the rest, by its month.
 * What has no date goes in «Antes».
 */
fun groupWhatsNew(items: List<WhatsNewItem>, today: Long): List<WhatsNewGroup> {
    // The month heads the group: with an initial capital.
    val months = SpanishCalendar.MONTHS.map { month -> month.replaceFirstChar { it.uppercase() } }
    val label = { item: WhatsNewItem ->
        val date = item.news.date
        val day = date?.let(HostedAppUpdates::epochDay)
        when {
            day == null -> Texts.Onboarding.earlier
            today - day in 0..6 -> Texts.Onboarding.thisWeek
            else -> months.getOrNull((date.substring(5, 7).toIntOrNull() ?: 0) - 1) ?: Texts.Onboarding.earlier
        }
    }
    return items.groupBy(label).map { (name, group) ->
        WhatsNewGroup(name, group.filter { it.news.kind == NewsKind.Feature }, group.filter { it.news.kind == NewsKind.Content })
    }
}

/** What decides which what's-new items apply to the person: no network, no state, so that it can be tested. */
internal object TipsPlanner {
    private val MONTHS: List<String> get() = SpanishCalendar.MONTHS_SHORT.map { it.uppercase() }

    /**
         * The ones that can be shown today in this app ([platform], [appVersion]) to someone who has the roles [audiences], from
         * oldest to newest (so they are announced in the order they came out). One with a date, version or role the
         * app does not understand does not appear: something misconfigured is never shown.
         */
    fun eligible(catalog: TipsCatalog, platform: String, appVersion: String, today: Long, audiences: Set<String>): List<NewsDto> =
        catalog.news
            .filter { it.id.isNotBlank() && it.title.isNotBlank() }
            .filter { it.platforms.isEmpty() || platform in it.platforms }
            .filter { n -> n.sinceVersion?.let { v -> VERSION.matches(v) && AppVersion.isAtLeast(appVersion, v) } ?: true }
            .filter { n -> n.from?.let { d -> HostedAppUpdates.epochDay(d)?.let { today >= it } ?: false } ?: true }
            .filter { n -> n.until?.let { d -> HostedAppUpdates.epochDay(d)?.let { today <= it } ?: false } ?: true }
            .filter { it.audience == NewsDto.EVERYONE || it.audience in audiences }
            .sortedBy { it.from?.let(HostedAppUpdates::epochDay) ?: Long.MIN_VALUE }

    /** The next what's-new item they have not seen (the oldest), or null. */
    fun next(eligible: List<NewsDto>, seen: Set<String>): NewsDto? = eligible.firstOrNull { it.id !in seen }

    fun news(dto: NewsDto) = News(
        id = dto.id,
        title = dto.title,
        text = dto.text,
        icon = dto.icon,
        action = dto.action?.takeIf { it.isNotBlank() },
        anchor = dto.anchor?.takeIf { it.isNotBlank() },
        dateLabel = dto.from?.let(::dateLabel),
        kind = NewsKind.Feature,
        date = dto.from,
        steps = dto.steps.filter { it.isNotBlank() }.take(3),
        button = dto.button?.takeIf { it.isNotBlank() },
    )

    /** The new content that is current today, from oldest to newest. */
    fun content(catalog: ContentCatalog, today: Long): List<ContentDto> = catalog.contenido
        .filter { it.id.isNotBlank() && it.title.isNotBlank() && !it.action.isNullOrBlank() }
        .filter { n -> n.from?.let { d -> HostedAppUpdates.epochDay(d)?.let { today >= it } ?: false } ?: true }
        .filter { n -> n.until?.let { d -> HostedAppUpdates.epochDay(d)?.let { today <= it } ?: false } ?: true }
        .sortedBy { it.from?.let(HostedAppUpdates::epochDay) ?: Long.MIN_VALUE }

    fun news(dto: ContentDto) = News(
        id = dto.id,
        title = dto.title,
        text = dto.line,
        icon = dto.icon,
        action = dto.action,
        anchor = null,
        dateLabel = dto.from?.let(::dateLabel),
        kind = NewsKind.Content,
        date = dto.from,
    )

    fun tour(catalog: TipsCatalog): List<TourStep> =
        catalog.tour.filter { it.anchor.isNotBlank() && it.title.isNotBlank() }.map { TourStep(it.anchor, it.title, it.text) }

    /** "2026-11-27" → "27 NOV". */
    fun dateLabel(date: String): String? {
        val m = Regex("""\d{4}-(\d{2})-(\d{2})""").matchEntire(date.trim()) ?: return null
        val (mm, dd) = m.destructured
        return Texts.Onboarding.shortDate(MONTHS.getOrNull(mm.toInt() - 1) ?: return null, dd.toInt())
    }

    private val VERSION = Regex("""\d+(\.\d+){0,2}""")
}
