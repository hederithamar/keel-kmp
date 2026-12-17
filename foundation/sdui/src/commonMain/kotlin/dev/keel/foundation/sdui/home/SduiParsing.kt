package dev.keel.foundation.sdui.home

import dev.keel.foundation.common.attempt
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * What is common for reading SDUI tolerantly. The screen parser of foundation:dashboard uses it
 * (hub and verticals' homes), so all of them read sections the same way.
 */
object SduiParsing {

    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        classDiscriminator = "type"
    }

    /**
         * Replaces `{{key}}` with its value, escaped so that the JSON stays valid.
         * `{{key|text}}` uses `text` if the variable does not exist or is empty (e.g. a user without an address).
         * A variable with neither a value nor a default text ends up empty (the braces are never shown).
         */
    fun resolveVariables(raw: String, variables: Map<String, String>): String =
        VARIABLE.replace(raw) { match ->
            val value = variables[match.groupValues[1]]?.takeIf { it.isNotBlank() }
            value?.escapeJson() ?: match.groups[2]?.value.orEmpty()
        }

    private val VARIABLE = Regex("""\{\{\s*([A-Za-z0-9_.]+)\s*(?:\|([^}]*))?\}\}""")

    /**
         * Reads each section separately: an unknown type, a broken section or a repeated id are omitted
         * (and noted in [skipped]) and the rest carries on. Sections inside tabs are read the same way,
         * and their ids share [seenIds] with the first level because the list uses them as a key.
         */
    fun parseSections(
        elements: List<JsonElement>,
        skipped: MutableList<String>,
        seenIds: MutableSet<String> = mutableSetOf(),
    ): List<HomeSection> = elements.mapNotNull { element ->
        val id = element.field("id")
        if (id != null && id in seenIds) {
            skipped += "duplicate id: $id"
            return@mapNotNull null
        }
        id?.let { seenIds += it }
        val section = attempt { decode(element, skipped, seenIds) }.getOrNull()
        if (section == null) {
            id?.let { seenIds -= it }
            skipped += element.describe()
        }
        section
    }

    private fun decode(element: JsonElement, skipped: MutableList<String>, seenIds: MutableSet<String>): HomeSection? {
        val type = element.field("type")
        // The project's own types (SectionKind) and then the base's: an unknown one fails and is omitted.
        SectionKinds.named(type)?.let { return json.decodeFromJsonElement(it.serializer, element) }
        if (type != TabsType) return json.decodeFromJsonElement(BaseSection.serializer(), element)

        val raw = json.decodeFromJsonElement(RawTabs.serializer(), element)
        val tabs = raw.tabs.distinctBy { it.id }.map { tab ->
            SectionTab(tab.id, tab.label, tab.leading, parseSections(tab.sections, skipped, seenIds))
        }
        return TabsSection(raw.id, tabs).takeIf { tabs.isNotEmpty() }
    }

    private const val TabsType = "tabs"

    @Serializable
    private data class RawTabs(val id: String, val tabs: List<RawTab>)

    @Serializable
    private data class RawTab(
        val id: String,
        val label: String,
        val leading: String? = null,
        val sections: List<JsonElement> = emptyList(),
    )

    private fun JsonElement.field(name: String): String? =
        ((this as? JsonObject)?.get(name) as? JsonPrimitive)?.contentOrNull

    private fun JsonElement.describe(): String =
        if (this is JsonObject) "section ${field("type")}/${field("id")}" else "invalid section" // fixed-text: layout diagnostic for developers, it never reaches the screen

    private fun String.escapeJson(): String = buildString {
        for (c in this@escapeJson) {
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                else -> append(c)
            }
        }
    }
}
