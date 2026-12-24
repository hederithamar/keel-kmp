package dev.keel.foundation.dashboard

import dev.keel.foundation.common.CivilDate
import dev.keel.foundation.designsystem.model.CampaignHeroModel
import dev.keel.foundation.designsystem.model.HeroModel
import dev.keel.foundation.designsystem.model.LocationHeaderModel
import dev.keel.foundation.designsystem.model.NoticeModel
import dev.keel.foundation.designsystem.model.SearchBarModel
import dev.keel.foundation.designsystem.model.HubNavItemModel
import dev.keel.foundation.designsystem.model.VerticalItemModel
import dev.keel.foundation.sdui.home.HomeSection
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/**
 * A server-built screen. Two zones:
 * - [chrome]: the screen's native frame (top bar, hero, bars). The server picks the type (`simple`
 *   for the verticals, `hub` for the main home) and its data; the behavior (scroll, glass,
 *   going back) is implemented by Compose once per type.
 * - [sections]: the body, the same typed sections as the hub home (see `HomeSection`).
 *
 * Schema v1 (JSON):
 * ```
 * { "schemaVersion": 1,
 *   "chrome": { "type": "simple", "title": "🛒 Mercado", "hero": { "title": "Mercado", ... } },
 *   "sections": [ { "type": "tabs", "id": "aisles", "tabs": [ ... ] } ] }
 * ```
 */
data class ScreenLayout(
    val schemaVersion: Int = ScreenLayoutParser.SUPPORTED_SCHEMA,
    val chrome: ScreenChrome = SimpleChrome(title = ""),
    val sections: List<HomeSection> = emptyList(),
)

/**
 * The screen's frame. To add one: a class with its @SerialName and its branch in `DashboardScreen`.
 * An app that does not know the type discards the server's layout and uses the bundled one.
 */
@Serializable
sealed interface ScreenChrome

/** Top bar with title, back and profile; optionally a hero at the start of the content. */
@Serializable
@SerialName("simple")
data class SimpleChrome(
    val title: String,
    val hero: HeroModel? = null,
    /**
     * With text (what the empty field says), a "Filtra" field on top: as you type, only the tiles of the `tile_grid`s
     * whose name matches remain (ignoring accents and case); the rest is hidden. The «Todo» screen uses it.
     */
    val filter: String? = null,
) : ScreenChrome

/**
 * The main home. In layers (see `HubDashboard`):
 * - [hero]: edge-to-edge campaign, pinned behind; it blurs while the content sheet covers it.
 * - [location]: the top bar's title (whatever the server sets: your branch, the app's name); with its
 *   `action`, it can be tapped. The profile sits next to it.
 * - [verticals]: large cards that, on reaching the top, transform into the top bar's compact row.
 *   They are matched against the installed verticals (`FeatureEntry`): those the app does not have show as
 *   "No disponible" and the installed ones the server did not mention are added at the end.
 * - [bottomBar]: floating search and notice, pinned at the bottom.
 */
@Serializable
@SerialName("hub")
data class HubChrome(
    val hero: CampaignHeroModel? = null,
    val location: LocationHeaderModel? = null,
    val verticals: List<VerticalItemModel> = emptyList(),
    val bottomBar: HubBottomBar = HubBottomBar(),
    /**
     * The navigation that is built when scrolling down. With it the hub no longer draws the verticals row
     * (they stay in the chrome for whoever uses them); without it, the hub looks as before.
     */
    val nav: List<HubNavItemModel> = emptyList(),
    /** With `nav`: the current destination (filled); without it, the first. */
    val navSelected: String? = null,
    /** With `nav`: the action of the "⌄" button at the end of the navigation (e.g. "all"). */
    val navMore: String? = null,
    /**
     * With `nav` and a hero: the navigation shows from the start, over the hero, instead of appearing when the
     * hero leaves (home).
     */
    val navOverHero: Boolean = false,
    /**
     * Profile: instead of the location, the top bar carries "←" and this title (the person's name), which
     * appears when the sheet covers the hero. Without `nav`, there is no verticals row.
     */
    val title: String? = null,
    /**
     * Home carousel: what is manually marked as featured (a campaign, an event) comes after
     * [hero], in the same space, with its dates (`from`/`until`); it leaves by itself when it expires. With nothing current, only [hero].
     */
    val featured: List<CampaignHeroModel> = emptyList(),
    /** The bottom search: false if the app has no search ([AppActions]). It does not come from the server. */
    @Transient val searchBar: Boolean = true,
) : ScreenChrome {
    /**
     * The rotating covers: [hero] first and then the featured items (already filtered by date, see [featuredOn]). If [hero]
     * was hidden, the featured ones continue: the first takes its place.
     */
    val heroes: List<CampaignHeroModel> get() = listOfNotNull(hero) + featured
}

/** How many featured items fit at once (plus the usual cover): with more, the cover gets lost among so many. */
internal const val MAX_FEATURED = 3

/**
 * The layout's featured items and, after them, those marked from the app ([fromApp]), without repeating what opens the
 * same thing (the layout's wins).
 */
internal fun withAppFeatured(fromLayout: List<CampaignHeroModel>, fromApp: List<CampaignHeroModel>): List<CampaignHeroModel> =
    (fromLayout + fromApp).distinctBy { it.action ?: it.id }

/**
 * What is manually featured in the layout [raw] (`chrome.featured` of `home.json`) current on day [today] (days since 1970, in
 * the app's time zone). For whoever needs to know whether something is already in the carousel without drawing the screen.
 */
fun layoutFeatured(raw: String, today: Long): List<CampaignHeroModel> =
    (ScreenLayoutParser.parse(raw).layout?.chrome as? HubChrome)?.featuredOn(today)?.featured.orEmpty()

/** [HubChrome.featuredOn], on the whole screen. */
internal fun ScreenLayout.withFeaturedOf(today: Long): ScreenLayout =
    (chrome as? HubChrome)?.let { copy(chrome = it.featuredOn(today)) } ?: this

/** Leaves in [HubChrome.featured] only what is current on day [today] (days since 1970, in the app's time zone); without dates, always. */
internal fun HubChrome.featuredOn(today: Long): HubChrome = copy(
    featured = featured.filter { item ->
        val from = item.from?.let(CivilDate::epochDayOf)
        val until = item.until?.let(CivilDate::epochDayOf)
        (from == null || today >= from) && (until == null || today <= until)
    }.take(MAX_FEATURED),
)

@Serializable
data class HubBottomBar(
    val search: SearchBarModel? = null,
    val notice: NoticeModel? = null,
)
