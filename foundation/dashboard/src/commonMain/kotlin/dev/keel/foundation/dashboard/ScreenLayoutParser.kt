package dev.keel.foundation.dashboard

import dev.keel.foundation.common.attempt
import dev.keel.foundation.sdui.home.SduiParsing
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonArray

/** Parsing result: [layout] is null if the JSON is no good; [skipped] lists what was omitted. */
data class ScreenLayoutResult(
    val layout: ScreenLayout?,
    val skipped: List<String> = emptyList(),
)

/**
 * Reads a server screen with the same tolerance as the home:
 * - Sections are read one by one (see `SduiParsing.parseSections`): what is broken or unknown is omitted.
 * - Without `chrome` a simple one with no title is used. An unknown `chrome`, a schema newer than
 *   [SUPPORTED_SCHEMA] or invalid JSON return layout = null and the screen uses its bundled layout.
 * - Variables: `{{user.firstName}}` in any text.
 */
object ScreenLayoutParser {
    const val SUPPORTED_SCHEMA = 1

    @Serializable
    private data class RawScreenLayout(
        val schemaVersion: Int = SUPPORTED_SCHEMA,
        val chrome: JsonElement? = null,
        val sections: List<JsonElement> = emptyList(),
    )

    /**
     * [has]: what the person has, for `"requires"` (today only `"branch"`: they have a branch). A section, tile or
     * row with `"requires": "branch"` is removed if they do not have it (the hours of their branch for someone who has not
     * chosen one yet). Versions that do not know the field ignore it and show it.
     */
    fun parse(
        raw: String,
        variables: Map<String, String> = emptyMap(),
        has: Set<String> = setOf(BRANCH),
    ): ScreenLayoutResult {
        val json = SduiParsing.json
        val layout = attempt {
            json.decodeFromString(RawScreenLayout.serializer(), SduiParsing.resolveVariables(raw, variables))
        }.getOrNull() ?: return ScreenLayoutResult(layout = null, skipped = listOf("invalid layout")) // fixed-text: layout diagnostic for developers, it never reaches the screen
        if (layout.schemaVersion > SUPPORTED_SCHEMA) {
            return ScreenLayoutResult(layout = null, skipped = listOf("schemaVersion ${layout.schemaVersion} not supported"))
        }
        // The chrome is pruned too: a hero with `"requires": "branch"` does not show without a branch.
        val chrome = layout.chrome
            ?.let { prune(it, has) }
            ?.let { attempt { json.decodeFromJsonElement(ScreenChrome.serializer(), it) }.getOrNull() }
            ?: if (layout.chrome == null) SimpleChrome(title = "") else null
        if (chrome == null) return ScreenLayoutResult(layout = null, skipped = listOf("chrome not supported"))

        val skipped = mutableListOf<String>()
        val sections = SduiParsing.parseSections(layout.sections.mapNotNull { prune(it, has) }, skipped)
        return ScreenLayoutResult(ScreenLayout(layout.schemaVersion, chrome, sections), skipped)
    }

    /** The field that applies to any object and is resolved before reading the section (it belongs to no model). */
    const val REQUIRES = "requires"

    /** What can be asked for in `"requires"`. */
    const val BRANCH = "branch"

    /**
     * Removes what asks for something the person does not have ([REQUIRES]), at any level (sections, tiles, rows, tabs).
     * What is hidden is removed later, with the screen complete (`ScreenReach.kt`).
     */
    internal fun prune(element: JsonElement, has: Set<String>): JsonElement? = when (element) {
        is JsonObject -> {
            val needs = (element[REQUIRES] as? JsonPrimitive)?.contentOrNull
            if (needs != null && needs !in has) null else JsonObject(element.mapValues { (_, v) -> prune(v, has) ?: JsonNull })
        }
        is JsonArray -> JsonArray(element.mapNotNull { prune(it, has) })
        else -> element
    }
}
