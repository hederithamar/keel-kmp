package dev.keel.foundation.designsystem.model

import dev.keel.foundation.common.Texts
import dev.keel.foundation.model.ActionUri

import dev.keel.foundation.designsystem.token.ColorValue
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Models for the "feed"-style home shells. Data only.
 *
 * - `action`: opaque URI that the component returns when tapped (e.g. "vertical/market",
 *   "store/123", "search"). The DS does not interpret it; the app does. See [ActionUri].
 * - `artwork`: emoji or decorative text while there are no images.
 * - `imageUrl`: reserved for remote images (when we add an image loader).
 *   If empty, `artwork` is used.
 */

@Serializable
data class LocationHeaderModel(
    /** Short name, in bold ("Downtown"). */
    val label: String,
    val address: String = "",
    /** What it opens when tapped in the hub bar (e.g. switching branch); without it, it is read-only. */
    val action: String? = null,
)

@Serializable
data class VerticalItemModel(
    val id: String,
    /** Short name: the one in the top bar's compact row ("Store"). */
    val title: String,
    /** Full name for the large card ("Online store"); without it, [title]. */
    val fullTitle: String? = null,
    /** Short fact under the title, e.g. "15 min". */
    val subtitle: String? = null,
    /** Design system line icon ("home", "compass"…; see `KeelIcons`). Wins over [artwork]. */
    val icon: String? = null,
    val artwork: String? = null,
    val imageUrl: String? = null,
    /**
     * The vertical's color (its own identity); the text is white, so it must
     * give 4.5:1 with white. Without it, the card uses [tone].
     */
    val background: ColorValue? = null,
    /** Theme color for verticals without an identity of their own: the brand's (brand) or the accent (accent). */
    val tone: Tone = Tone.Brand,
    /** false = shown dimmed with "Unavailable" (e.g. the app does not include that vertical). */
    val enabled: Boolean = true,
    val action: String? = null,
)

@Serializable
data class InfoRowModel(
    val title: String,
    val message: String? = null,
    val leading: String? = null,
    val action: String? = null,
)

@Serializable
data class SectionTitleModel(
    val title: String,
    val subtitle: String? = null,
    /** If there is an action, the "see more" arrow is shown. */
    val action: String? = null,
    /** The text to the right of the title, in gold ("See all", "December 12"). With an action and without it, it says "See all". */
    val trailing: String? = null,
)

@Serializable
data class StoreCardModel(
    val id: String,
    val name: String,
    val etaMinutes: Int? = null,
    val rating: Double? = null,
    val reviews: Int? = null,
    /** Fast delivery: changes the time icon (a bolt instead of a clock). */
    val express: Boolean = false,
    val badge: String? = null,
    val artwork: String? = null,
    val imageUrl: String? = null,
    val background: ColorValue? = null,
    val action: String? = null,
)

/** A block's color family: it comes from the theme, so it respects light and dark. */
@Serializable
enum class Tone {
    @SerialName("brand") Brand,
    @SerialName("campaign") Campaign,
    @SerialName("accent") Accent,
    /** Secondary surface with the icon in the brand color: the daily-use items in "All" (it does not compete with the verticals). */
    @SerialName("soft") Soft,
}

@Serializable
data class PromoBannerModel(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val eyebrow: String? = null,
    /** If there is no [background], the color comes from here. */
    val tone: Tone = Tone.Brand,
    val artwork: String? = null,
    val imageUrl: String? = null,
    val background: ColorValue? = null,
    val action: String? = null,
)

/**
 * A past stream in the list (`stream_list` section): thumbnail with play, [title], the
 * brands of [platforms] with [meta] ("Nov 28") and [duration], and the arrow. [muted]: shown dimmed (hidden, only an
 * admin sees it).
 */
@Serializable
data class StreamRowModel(
    val title: String,
    val meta: String? = null,
    val platforms: List<String> = emptyList(),
    val action: String? = null,
    val muted: Boolean = false,
    /** "1 h 42 min": goes at the end of [meta]. */
    val duration: String? = null,
)

/**
 * A live stream as a shortcut (`live_card` section): the red pill [liveLabel] and
 * [meta] ("since 11:02") on top, [title] in the middle and, below, the platforms ([platforms]: "youtube", "facebook") with
 * their name and the [ctaLabel] button with a video icon. No player: the whole card leads to [action].
 */
@Serializable
data class LiveCardModel(
    val title: String,
    val meta: String? = null,
    val platforms: List<String> = emptyList(),
    val platformsLabel: String? = null,
    val liveLabel: String = Texts.Design.live,
    val ctaLabel: String = Texts.Design.watchNow,
    /** The button's icon (from `KeelIcons`): "play" to watch, "edit" to manage. */
    val ctaIcon: String = "play",
    val action: String? = null,
)

@Serializable
data class CampaignBannerModel(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val eyebrow: String? = null,
    val tone: Tone = Tone.Campaign,
    val ctaLabel: String? = null,
    val artwork: String? = null,
    val imageUrl: String? = null,
    val background: ColorValue? = null,
    val action: String? = null,
)

/**
 * The entry to a section that is used by searching ([dev.keel.foundation.designsystem.component.KeelSearchPrompt]): a catalog
 * on the home screen, as a banner. [hint], what can be searched there; [motif], the section's seal (one of `HeroMotifs`).
 */
@Serializable
data class SearchPromptModel(
    val eyebrow: String,
    val title: String,
    val hint: String,
    val action: String,
    val motif: String? = null,
)

@Serializable
data class SearchBarModel(
    /** Suggestions that rotate in the placeholder ("Search \"sushi\""). */
    val hints: List<String> = emptyList(),
    val action: String? = ActionUri.SEARCH,
    /**
     * What each hint suggests looking for, in the same order as [hints] (an action, `""` if it is nothing in particular): with
     * its section hidden, that hint is not shown.
     */
    val hintOpens: List<String> = emptyList(),
)

@Serializable
data class NoticeModel(
    val title: String,
    val message: String? = null,
    val leading: String? = null,
    /** Counter on the right (e.g. 3 more notices). */
    val count: Int? = null,
    val action: String? = null,
)

/** In JSON: "image", "gif", "video". An unknown type falls back to the model default (image). */
@Serializable
enum class MediaType {
    @SerialName("image") Image,
    @SerialName("gif") Gif,
    @SerialName("video") Video,
}

/**
 * Visual media (image, gif or video). While there is no image loader or player,
 * [placeholder] is drawn with animated [artwork]; with `url` the component will use the real media.
 */
@Serializable
data class MediaModel(
    val type: MediaType = MediaType.Image,
    val url: String? = null,
    /** Color while loading (and the art's background). */
    val placeholder: ColorValue? = null,
    val artwork: String? = null,
)

/** Full-screen campaign hero (passes behind the status bar) with a button at the bottom. */
@Serializable
data class CampaignHeroModel(
    val id: String,
    val media: MediaModel,
    /** Optional texts over the media; if the art already carries them, they are omitted. */
    val eyebrow: String? = null,
    val title: String? = null,
    val subtitle: String? = null,
    val ctaLabel: String? = Texts.Common.seeMore,
    val action: String? = null,
    /** Second button next to the main one (e.g. share): a KeelIcons icon and its action. */
    val secondaryIcon: String? = null,
    val secondaryAction: String? = null,
    /**
     * With text, the second button is a pill with a border and that text (e.g. "Get directions") instead of the round one.
     * Without [secondaryAction] (or if empty) it is not drawn.
     */
    val secondaryLabel: String? = null,
    /** Lines with an icon under the subtitle (e.g. the address); empty ones are not drawn. */
    val details: List<IconLineModel> = emptyList(),
    /**
     * Drawing of the brand hero, at the bottom right next to the buttons (one of `HeroMotifs`): `"sprout"` (a sprout),
     * `"dots"` (a grid of dots), `"highlight"` (a highlighted line) or `"pieces"` (some pieces); without it, plain.
     */
    val motif: String? = null,
    /** Brand hero: the person's initial in a gold circle next to the title (Profile). */
    val avatar: String? = null,
    /** `"chips"`: the [details] go as pills in a row (the branch and the group in Profile); without it, lines. */
    val detailsStyle: String? = null,
    /** Figures in little boxes under the detail (Profile: the streak, the days of the year); empty ones are not drawn. */
    val stats: List<HeroStatModel> = emptyList(),
    /** In the home screen's featured items (`HubChrome.featured`): "YYYY-MM-DD", from and until when it is shown (inclusive). */
    val from: String? = null,
    val until: String? = null,
    /**
     * The cover's color family, by its key (`ColorFamilies.of`: "teal", "amber"…): it is drawn with its gradient;
     * without it, the color of its motif or the brand blue.
     */
    val family: String? = null,
)

/** A hero figure: the big value ("🔥 12 days") and what it is ("streak"). */
@Serializable
data class HeroStatModel(
    val value: String,
    val label: String = "",
)

/**
 * A row of an options group (Profile): icon in its colored box ([tone]), title, fact and, at the end, a short
 * [value] in a pill or a [count] in red. [id] is its testTag. [style]: `"featured"` (its own card in soft gold:
 * My roles), `"button"` (full-width button with a border: Sign out) or `"danger"` (centered red text
 * with its note: Delete my account); without it, a row of the group.
 */
@Serializable
data class OptionModel(
    val title: String,
    val tag: String? = null,
    val subtitle: String? = null,
    val value: String? = null,
    val count: Int? = null,
    val icon: String? = null,
    /** `brand`, `accent`, `campaign`, `success`, `streak`, `error` or `neutral`; without it, `brand`. */
    val tone: String? = null,
    val action: String? = null,
    val style: String? = null,
) {
    companion object {
        const val STYLE_FEATURED = "featured"
        const val STYLE_BUTTON = "button"
        const val STYLE_DANGER = "danger"
    }
}

/**
 * A hub navigation destination (`hub` chrome, `nav`). The row appears when the hero leaves the view and each destination
 * enters once you have passed the [after] section (its id in the layout); `"end"`, on reaching the end; without [after], from the
 * start. [action] `"top"` goes back to the top of the list.
 *
 * [dock]: at the top it is one more segment, with its name only; when scrolling down it leaves the pill and becomes its [icon]
 * in a circle next to the bell (`KeelHubMorphBar`).
 *
 * [whenHidden]: with what [action] opens hidden, this other destination takes its place, so the navigation does not end up
 * with a gap. A version that does not know it just shows one less.
 */
@Serializable
data class HubNavItemModel(
    val id: String,
    val title: String,
    val icon: String? = null,
    val action: String? = null,
    val after: String? = null,
    val dock: Boolean = false,
    val whenHidden: HubNavItemModel? = null,
)
