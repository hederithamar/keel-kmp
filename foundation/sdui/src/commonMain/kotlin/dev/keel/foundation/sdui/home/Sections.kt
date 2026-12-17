package dev.keel.foundation.sdui.home

import dev.keel.foundation.designsystem.model.SearchPromptModel
import dev.keel.foundation.designsystem.model.AccordionItemModel
import dev.keel.foundation.designsystem.model.ArticleCardModel
import dev.keel.foundation.designsystem.model.ChipGroupModel
import dev.keel.foundation.designsystem.model.ContactCardModel
import dev.keel.foundation.designsystem.model.PersonModel
import dev.keel.foundation.designsystem.model.ResourceItemModel
import dev.keel.foundation.designsystem.model.TileLayout
import dev.keel.foundation.designsystem.model.TileModel
import dev.keel.foundation.designsystem.model.HighlightModel
import dev.keel.foundation.designsystem.model.NextLinkModel
import dev.keel.foundation.designsystem.model.NumberedItemModel
import dev.keel.foundation.designsystem.model.TopicCardModel
import dev.keel.foundation.designsystem.model.CampaignBannerModel
import dev.keel.foundation.designsystem.model.LiveCardModel
import dev.keel.foundation.designsystem.model.StreamRowModel
import dev.keel.foundation.designsystem.model.CardModel
import dev.keel.foundation.designsystem.model.NoticeStripModel
import dev.keel.foundation.designsystem.model.ChipModel
import dev.keel.foundation.designsystem.model.InfoRowModel
import dev.keel.foundation.designsystem.model.PromoBannerModel
import dev.keel.foundation.designsystem.model.RichBlockModel
import dev.keel.foundation.designsystem.model.SectionTitleModel
import dev.keel.foundation.designsystem.model.ShortcutCardModel
import dev.keel.foundation.designsystem.model.ShortcutLeadModel
import dev.keel.foundation.designsystem.model.StoreCardModel
import dev.keel.foundation.designsystem.model.OptionModel
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Body sections of any server-built screen (the hub and the verticals' homes,
 * see foundation:dashboard). They are read with `SduiParsing.parseSections` and drawn with `homeSections`.
 */

/**
 * A body section. The JSON "type" field picks the class.
 * To add a type: a class here with its @SerialName, its branch in the renderer and its test.
 * Old apps that do not know it simply omit it.
 */
@Serializable
sealed interface HomeSection {
    val id: String
}

@Serializable
@SerialName("chip_row")
data class ChipRowSection(
    override val id: String,
    val items: List<ChipModel>,
    val header: SectionTitleModel? = null,
    /** true: compact chips that wrap into several rows, all in view; false: a single row that scrolls. */
    val wrap: Boolean = false,
) : HomeSection

@Serializable
@SerialName("info_row")
data class InfoRowSection(override val id: String, val row: InfoRowModel) : HomeSection

@Serializable
@SerialName("store_carousel")
data class StoreCarouselSection(
    override val id: String,
    val header: SectionTitleModel,
    val items: List<StoreCardModel>,
) : HomeSection

@Serializable
@SerialName("banner_carousel")
data class BannerCarouselSection(
    override val id: String,
    val header: SectionTitleModel? = null,
    val items: List<PromoBannerModel>,
) : HomeSection

@Serializable
@SerialName("campaign_banner")
data class CampaignBannerSection(override val id: String, val banner: CampaignBannerModel) : HomeSection

/** Previous broadcasts: a card with one row per broadcast. */
@Serializable
@SerialName("stream_list")
data class StreamListSection(
    override val id: String,
    val items: List<StreamRowModel>,
    val header: SectionTitleModel? = null,
) : HomeSection

/** A live broadcast as a shortcut, with no player. */
@Serializable
@SerialName("live_card")
data class LiveCardSection(override val id: String, val card: LiveCardModel, val header: SectionTitleModel? = null) : HomeSection

/** Carousel of articles or news (image, category, title and date). */
@Serializable
@SerialName("article_carousel")
data class ArticleCarouselSection(
    override val id: String,
    val header: SectionTitleModel? = null,
    val items: List<ArticleCardModel>,
    /** `"share"` = the first image as a vertical of something to share (`KeelShareCard`); without it, the usual cards. */
    val layout: String? = null,
) : HomeSection

/** The entry to a section that is used by searching, with its brand (a catalog, a directory). */
@Serializable
@SerialName("search_prompt")
data class SearchPromptSection(override val id: String, val prompt: SearchPromptModel) : HomeSection

/** A notice you have not opened yet, as a strip. Normally the app builds it in a [SlotSection]. */
@Serializable
@SerialName("notice_strip")
data class NoticeStripSection(override val id: String, val strip: NoticeStripModel) : HomeSection

/** Notices in a list: the unread ones with an accent. Normally the app builds them in a [SlotSection]. */
@Serializable
@SerialName("notice_list")
data class NoticeListSection(
    override val id: String,
    val header: SectionTitleModel? = null,
    val items: List<NoticeStripModel>,
) : HomeSection

/**
 * A place in the layout that the app fills with data for each person (e.g. `"slot": "profile.options"`, the options
 * of their profile). The server decides where it goes; the feature that knows it provides the sections. Without anyone to fill it, it is not
 * shown. [params] refine what it asks for (e.g. `{"group": "ventas"}`); a version that does not know them ignores them.
 */
@Serializable
@SerialName("slot")
data class SlotSection(override val id: String, val slot: String, val params: Map<String, String> = emptyMap()) : HomeSection

/** Long text in blocks (articles, guides, policies). Each block is a list item. */
@Serializable
@SerialName("rich_text")
data class RichTextSection(override val id: String, val blocks: List<RichBlockModel>) : HomeSection

/** A card that answers a question with a title or number, chips or rows and a link. */
@Serializable
@SerialName("topic_card")
data class TopicCardSection(override val id: String, val card: TopicCardModel) : HomeSection

/** A list of numbered items (an index, a guide's steps). */
@Serializable
@SerialName("numbered_list")
data class NumberedListSection(
    override val id: String,
    val header: SectionTitleModel? = null,
    val items: List<NumberedItemModel>,
) : HomeSection

/** Collapsible groups of reading blocks. */
@Serializable
@SerialName("accordion")
data class AccordionSection(override val id: String, val items: List<AccordionItemModel>) : HomeSection

/** Chips grouped by topic. */
@Serializable
@SerialName("chip_group")
data class ChipGroupSection(override val id: String, val groups: List<ChipGroupModel>) : HomeSection

/** A brand block with the essentials ("En breve"). */
@Serializable
@SerialName("highlight")
data class HighlightSection(override val id: String, val highlight: HighlightModel) : HomeSection

/** "Siguiente: …" at the end of a reading. */
@Serializable
@SerialName("next_link")
data class NextLinkSection(override val id: String, val link: NextLinkModel) : HomeSection

/** The people of a team: name, role and contact. */
@Serializable
@SerialName("people_list")
data class PeopleListSection(
    override val id: String,
    val header: SectionTitleModel? = null,
    val people: List<PersonModel>,
) : HomeSection

/** A featured action with context (help, contact). */
@Serializable
@SerialName("contact_card")
data class ContactCardSection(override val id: String, val card: ContactCardModel) : HomeSection

/** A list of resources (cover, title, who it is for). */
@Serializable
@SerialName("resource_list")
data class ResourceListSection(
    override val id: String,
    val header: SectionTitleModel? = null,
    val items: List<ResourceItemModel>,
) : HomeSection

/** A 2-column grid (groups, categories, organizations). */
@Serializable
@SerialName("tile_grid")
data class TileGridSection(
    override val id: String,
    val header: SectionTitleModel? = null,
    val tiles: List<TileModel>,
    val layout: TileLayout = TileLayout.Grid,
    /**
         * "Lo que más usas": the app fills it with the tiles from this same screen that you open the most (counted on the phone,
         * without sending data), up to 4; those in [tiles] fill the places that are missing (they are a new person's).
         */
    val usage: Boolean = false,
) : HomeSection

/**
 * Shortcuts to what is used often, two by two, with what you opened last. The app can build it in a
 * [SlotSection] or the server can send it.
 */
@Serializable
@SerialName("shortcut_cards")
data class ShortcutCardsSection(
    override val id: String,
    val header: SectionTitleModel? = null,
    val items: List<ShortcutCardModel>,
    /** Full width, before the cards (today's content). */
    val lead: ShortcutLeadModel? = null,
) : HomeSection

/**
 * A group of options (Profile): title as an eyebrow and rows with a colored icon, data and a value in a pill or a
 * counter. `layout: "tiles"` puts them as single-row tiles; `footer`, a small note at the end. Today the app builds it
 * (the `profile.options` slot).
 */
@Serializable
@SerialName("option_group")
data class OptionGroupSection(
    override val id: String,
    val title: String? = null,
    val items: List<OptionModel>,
    val layout: String? = null,
    val footer: String? = null,
) : HomeSection

/** A vertical list of cards (aisles, categories, options). */
@Serializable
@SerialName("card_list")
data class CardListSection(
    override val id: String,
    val header: SectionTitleModel? = null,
    val items: List<CardModel>,
) : HomeSection

/**
 * Tabs (chips) that switch the sections below. The content comes from the server;
 * which tab is active is client state. It starts on the first one.
 * Each tab's sections are read with the same tolerance as the first-level ones.
 */
@Serializable
@SerialName("tabs")
data class TabsSection(override val id: String, val tabs: List<SectionTab>) : HomeSection

@Serializable
data class SectionTab(
    val id: String,
    val label: String,
    val leading: String? = null,
    val sections: List<HomeSection> = emptyList(),
)
