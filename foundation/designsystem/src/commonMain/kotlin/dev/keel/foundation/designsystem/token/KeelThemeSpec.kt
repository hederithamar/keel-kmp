package dev.keel.foundation.designsystem.token

import dev.keel.foundation.common.attempt
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The complete theme as data. Today it comes from [Default]; tomorrow it can arrive from the server
 * as JSON (remote theming) without changing screens or components.
 */
@Serializable
data class KeelThemeSpec(
    val schemaVersion: Int = CURRENT_SCHEMA,
    val light: KeelColors = KeelColors.Light,
    val dark: KeelColors = KeelColors.Dark,
    val shapes: ShapeTokens = ShapeTokens(),
    val lightGlass: GlassTokens = GlassTokens.Light,
    val darkGlass: GlassTokens = GlassTokens.Dark,
) {
    companion object {
        const val CURRENT_SCHEMA = 1
        val Default = KeelThemeSpec()
    }
}

/**
 * Reads a remote theme tolerantly: it ignores unknown fields, fills in missing ones
 * and, if the JSON is invalid or from a newer schema, falls back to the default theme.
 */
object KeelThemeSpecParser {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun parse(raw: String): KeelThemeSpec {
        val spec = attempt { json.decodeFromString(KeelThemeSpec.serializer(), raw) }.getOrNull()
        return spec?.takeIf { it.schemaVersion <= KeelThemeSpec.CURRENT_SCHEMA } ?: KeelThemeSpec.Default
    }

    fun encode(spec: KeelThemeSpec): String = json.encodeToString(KeelThemeSpec.serializer(), spec)
}
