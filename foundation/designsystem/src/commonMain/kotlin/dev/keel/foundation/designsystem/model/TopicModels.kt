package dev.keel.foundation.designsystem.model

import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.token.ColorValue
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Models for topic and long-reading pages: text blocks, chips, topic cards, accordions,
 * contacts, resources and tiles. Data only.
 */

/** Kind of long-text block. An unknown one is read as a paragraph. */
@Serializable
enum class RichBlockKind {
    @SerialName("paragraph") Paragraph,
    /** Highlighted summary at the start (e.g. the essentials of an article). */
    @SerialName("summary") Summary,
    @SerialName("heading") Heading,
    /** Notes with the references of the paragraphs above ("¹ Guide, p. 12; ² Manual, ch. 3"). */
    @SerialName("references") References,
    /** A quotation with its source ([RichBlockModel.reference]). */
    @SerialName("quote") Quote,
    @SerialName("list") List,
}

/** A reading block: title, paragraph, reference note, quotation or list. */
@Serializable
data class RichBlockModel(
    val kind: RichBlockKind = RichBlockKind.Paragraph,
    val text: String = "",
    /** Only in [RichBlockKind.Quote]: where the quotation comes from. */
    val reference: String? = null,
    /** Only in [RichBlockKind.List]. */
    val items: kotlin.collections.List<String> = emptyList(),
    val ordered: Boolean = false,
)

/** A chip that can be tapped (or informational only if it has no action). */
@Serializable
data class LinkChipModel(val label: String, val action: String? = null)

/** A "label · fact" row (e.g. "Shipping · 8 questions"). */
@Serializable
data class LabelValueModel(val label: String, val value: String? = null)

/** Big number with its label ("28 · questions in three sections"). */
@Serializable
data class StatModel(val value: String, val label: String)

/**
 * A topic card: answers a question ("How does it work?") with a title or a number, chips or rows,
 * and a link to see everything.
 */
@Serializable
data class TopicCardModel(
    val eyebrow: String? = null,
    val title: String? = null,
    val stat: StatModel? = null,
    val chips: kotlin.collections.List<LinkChipModel> = emptyList(),
    val rows: kotlin.collections.List<LabelValueModel> = emptyList(),
    val linkLabel: String? = null,
    val action: String? = null,
)

/** Numbered item: an entry in an index, a step in a guide. */
@Serializable
data class NumberedItemModel(
    val number: String,
    val title: String? = null,
    val text: String? = null,
    /** Short fact below ("4 min · 4 topics"). */
    val meta: String? = null,
    val action: String? = null,
)

/** Collapsible group of reading blocks (a frequently asked question, "Why?"). */
@Serializable
data class AccordionItemModel(
    val title: String,
    val subtitle: String? = null,
    val blocks: kotlin.collections.List<RichBlockModel> = emptyList(),
    val expanded: Boolean = false,
)

/** Group of chips with their label ("Payments · 6"). */
@Serializable
data class ChipGroupModel(val title: String, val chips: kotlin.collections.List<LinkChipModel>)

/** Brand block with the essentials ("In brief") and a fact below. */
@Serializable
data class HighlightModel(val eyebrow: String? = null, val text: String, val meta: String? = null)

/** "Next: 2. Shipping". */
@Serializable
data class NextLinkModel(
    val label: String = Texts.Design.nextUp,
    val title: String,
    val action: String,
    /** `"closing"` = the closing of a cover: centered, the title on top and [label] in gold. */
    val layout: String? = null,
)

/** A person on a team: name, position and optional contact. */
@Serializable
data class PersonModel(
    val name: String,
    val role: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val imageUrl: String? = null,
)

/** An important action with context (help, support, contact): main button and links. */
@Serializable
data class ContactCardModel(
    val eyebrow: String? = null,
    val title: String? = null,
    val text: String? = null,
    val primary: LinkChipModel? = null,
    val links: kotlin.collections.List<LinkChipModel> = emptyList(),
)

/** Resource kind: changes the icon (download or page). */
@Serializable
enum class ResourceKind {
    @SerialName("page") Page,
    @SerialName("pdf") Pdf,
}

/** A resource: cover (or icon), title and who it is for. */
@Serializable
data class ResourceItemModel(
    val title: String,
    val subtitle: String? = null,
    val imageUrl: String? = null,
    val kind: ResourceKind = ResourceKind.Page,
    val action: String? = null,
)

/** A tile in a 2-column grid: number or title, one line, and whether it is highlighted. */
@Serializable
data class TileModel(
    val title: String,
    val subtitle: String? = null,
    val value: String? = null,
    val selected: Boolean = false,
    /** In a carousel: the image fills the card (a logo); the title remains as the accessible description. */
    val imageUrl: String? = null,
    /** In a carousel without an image: line icon (see `KeelIcons`) over the [tone] color. */
    val icon: String? = null,
    val tone: Tone = Tone.Brand,
    val action: String? = null,
    /** In `apps`: the tile's color (a vertical's identity); without it, [tone]'s. */
    val background: ColorValue? = null,
    /**
     * In `circles` and `apps`: a group's badge by its id ([dev.keel.foundation.designsystem.component.GroupBadges]). If
     * the app has it, it goes instead of [imageUrl] and [icon] (which stay for versions that don't).
     */
    val badge: String? = null,
)

/**
 * How tiles are laid out: a 2-column grid, square cards in a scrolling row, or
 * circles with the name below (smaller, so they do not compete with the verticals).
 */
@Serializable
enum class TileLayout {
    @SerialName("grid") Grid,
    @SerialName("carousel") Carousel,
    @SerialName("circles") Circles,
    /** Launcher-style grid of 4: color square with an icon and the name below. */
    @SerialName("apps") Apps,
}
