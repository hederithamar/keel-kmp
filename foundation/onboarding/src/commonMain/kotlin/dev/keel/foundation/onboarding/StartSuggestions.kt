package dev.keel.foundation.onboarding

import dev.keel.foundation.designsystem.component.ColorFamily

/** A row of "All set" to get started: its color family, what it is, what it says, its button and where it leads. */
data class StartLine(
    val family: ColorFamily,
    val eyebrow: String,
    val title: String,
    val detail: String?,
    val cta: String,
    val action: String,
)

/** What "All set" says at the end to someone just looking around (no branch): a title, a text and its rows. */
data class StartWelcome(val title: String, val text: String, val lines: List<StartLine>)

/**
 * What "All set" (the end of onboarding) suggests to get started, with the variables the app already loaded (the same
 * ones its screens use, see `ScreenVariables`). The base suggests nothing: without a `StartSuggestions` contributed with
 * `@IntoSet`, "All set" shows "How it turned out" (what was chosen). Tapping a row enters the app and opens its action.
 */
interface StartSuggestions {
    /** The title above the rows; [exploring] is someone just looking around (no branch). */
    fun title(exploring: Boolean): String

    /** The rows with what is already loaded ([vars]); what has not loaded yet is left out. Empty: "How it turned out". */
    fun lines(vars: Map<String, String>, exploring: Boolean): List<StartLine>

    /** What goes at the end for someone just looking around; null: nothing. */
    val welcome: StartWelcome? get() = null

    /** The note at the bottom for someone just looking around; null: the usual one. */
    val exploringNote: String? get() = null
}
