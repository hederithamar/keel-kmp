package dev.keel.foundation.designsystem.model

import dev.keel.foundation.common.Texts
import kotlinx.serialization.Serializable

/*
 * Models for the design system components: data only, no logic or callbacks.
 * Native screens build them from their state; foundation:sdui builds them
 * from the server JSON. Both paths end up in the same components.
 * Actions travel separately (callbacks in Compose; action ids in SDUI).
 */

@Serializable
enum class ButtonStyle { Primary, Secondary, Text }

@Serializable
data class ButtonModel(
    val text: String,
    val style: ButtonStyle = ButtonStyle.Primary,
    val enabled: Boolean = true,
    val loading: Boolean = false,
    val fullWidth: Boolean = true,
)

@Serializable
/**
 * [Code]: an invitation or access code (letters and numbers): in capitals and without autocorrect (the iOS keyboard
 * added a letter when you tapped outside the field).
 */
enum class TextFieldType { Text, Email, Password, Code, Number }

@Serializable
data class TextFieldModel(
    val label: String,
    val value: String,
    val type: TextFieldType = TextFieldType.Text,
    val error: String? = null,
    val enabled: Boolean = true,
    /** true on the last field of a form: the keyboard shows "Done". */
    val imeDone: Boolean = false,
    /** Long text (a notice, a description): grows to several lines instead of staying on one. */
    val multiline: Boolean = false,
)

@Serializable
data class CardModel(
    val title: String,
    val subtitle: String? = null,
    /** Emoji or short text that goes on the left. */
    val leading: String? = null,
    val showChevron: Boolean = false,
    /** Opaque action (see `ActionUri`); if present, the card can be tapped. */
    val action: String? = null,
)

/**
 * A shortcut to a destination that is used often (`shortcut_cards` section): the destination's icon ([icon], the same
 * as in "All"), its name, a short fact and, below, the last thing you opened ([recent]) or a hint ([hint]) if there is
 * none yet.
 */
@Serializable
data class ShortcutCardModel(
    val title: String,
    val subtitle: String? = null,
    val icon: String? = null,
    val action: String? = null,
    val recent: ShortcutRecentModel? = null,
    val hint: String? = null,
)

/**
 * What goes first in a section of shortcuts, at full width (e.g. today's item): [eyebrow] ("Today · 11:00"), [title]
 * ("Scheduled delivery"), [subtitle] ("Downtown · 3 packages") and its icon.
 *
 * - [weekday] and [day] ("SAT", "28"): the date as a block on the left; with it, the arrow goes on the right instead
 *   of the icon.
 * - [kind]: `"lead"` (the blue card) or `"create"` (there is nothing yet: the invitation to create it, with a dotted border).
 */
@Serializable
data class ShortcutLeadModel(
    val eyebrow: String,
    val title: String,
    val subtitle: String? = null,
    val icon: String? = null,
    val action: String? = null,
    val weekday: String? = null,
    val day: String? = null,
    val kind: String = "lead",
)

/** The last thing you opened in a shortcut: a short label ([badge], in the destination's color), its title and where it leads. */
@Serializable
data class ShortcutRecentModel(val badge: String, val text: String, val action: String)

/** Icons by name, so the server can ask for them without knowing Compose. */
@Serializable
enum class IconToken { Back, Profile, ChevronRight, Logout, Bookmark, BookmarkAdded }

@Serializable
data class TopBarAction(val id: String, val icon: IconToken, val contentDescription: String) {
    companion object {
        /** Built when requested: its text comes out in the language of the moment. */
        val Profile: TopBarAction get() = TopBarAction(id = "profile", icon = IconToken.Profile, contentDescription = Texts.Common.profile)

        /** Save to Profile › Saved; [saved] = it is already saved (the filled icon removes it). */
        fun save(saved: Boolean) = TopBarAction(
            id = SAVE_ID,
            icon = if (saved) IconToken.BookmarkAdded else IconToken.Bookmark,
            contentDescription = if (saved) Texts.Design.removeFromSaved else Texts.Common.save,
        )

        const val SAVE_ID = "save"
    }
}

@Serializable
data class TopBarModel(
    val title: String,
    val showBack: Boolean = false,
    val actions: List<TopBarAction> = emptyList(),
)

@Serializable
data class ChipModel(
    val id: String,
    val label: String,
    val selected: Boolean = false,
    /** Optional emoji on the left. */
    val leading: String? = null,
    /** Line icon on the left (see `KeelIcons`); wins over [leading]. */
    val icon: String? = null,
    /** Opaque action (see `ActionUri`). */
    val action: String? = null,
)

@Serializable
data class SectionHeaderModel(val title: String, val subtitle: String? = null)

/** A screen's main banner: art (emoji) over a gradient and texts in a glass panel. */
@Serializable
data class HeroModel(
    val title: String,
    val subtitle: String? = null,
    /** Short line above the title (e.g. "Hello, Ana"). */
    val eyebrow: String? = null,
    /** Large decorative emoji or text. When there are remote images, its URL will go here. */
    val artwork: String? = null,
)
