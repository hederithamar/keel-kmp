package dev.keel.foundation.designsystem.model

import kotlinx.serialization.Serializable

/*
 * Models for the cards the server draws: articles, quotes and notices. Data only.
 */

/** Article or news item for a carousel: image, category, title and date. */
@Serializable
data class ArticleCardModel(
    val id: String,
    val title: String,
    /** Short category, in capitals when drawn ("Article"). */
    val category: String? = null,
    /** Date or short fact ("October 27, 2026"). */
    val meta: String? = null,
    val imageUrl: String? = null,
    val action: String? = null,
    /** Without an image, the text that goes in its place with a curated design (a phrase from the article). */
    val quote: String? = null,
    /** The phrase's design: the id of one of `Designs` ("amanecer"); without it (or if it does not exist), the brand's. */
    val design: String? = null,
    /** The phrase is a quotation and goes with «» (false: own text). */
    val quoted: Boolean = true,
    /** The phrase is the first image of something to share, with its footer and its signature. */
    val art: CardArtModel? = null,
)

/** A quote with its source ([source]: who said it or where it comes from). */
@Serializable
data class QuoteModel(
    val text: String,
    val source: String = "",
    val eyebrow: String? = null,
    val action: String? = null,
)

/**
 * A notice: who publishes it (or "New · …"), the title and whether it is urgent. As a strip on the home screen it is one you have not
 * opened; in a list, [unread] marks the accent and [icon] ("megaphone", or "calendar" if it is an event).
 */
@Serializable
data class NoticeStripModel(
    val eyebrow: String,
    val title: String,
    val urgent: Boolean = false,
    val action: String? = null,
    val unread: Boolean = true,
    val icon: String? = null,
    /** With it, an "X" on the right that closes it (e.g. the hint "Are you near…?"). */
    val dismissAction: String? = null,
    /**
     * A line below the title. With it the strip is the "What's new" one: [icon] in a circle
     * instead of the dot, no [eyebrow] if it is empty, and "View" next to the "X".
     */
    val subtitle: String? = null,
)

/** A line with an icon from [dev.keel.foundation.designsystem.component.KeelIcons] ("pin", "clock", "person"). */
@Serializable
data class IconLineModel(val icon: String, val text: String)
