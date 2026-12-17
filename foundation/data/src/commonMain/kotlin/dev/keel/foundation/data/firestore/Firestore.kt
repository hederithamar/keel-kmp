package dev.keel.foundation.data.firestore

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * The Firestore REST API documents ({ "fields": { "x": { "stringValue": … } } }) as plain JSON and back,
 * to read and write them with the engine's same serializable models.
 */
object Firestore {
    /** The id of a document (the last part of its `name`). */
    fun idOf(document: JsonObject): String? = document["name"]?.jsonPrimitive?.contentOrNull?.substringAfterLast('/')

    /** A document's `fields` as plain JSON. */
    fun plain(document: JsonObject): JsonObject = plainFields(document["fields"] as? JsonObject)

    private fun plainFields(fields: JsonObject?): JsonObject =
        JsonObject(fields.orEmpty().mapValues { (_, v) -> plainValue(v.jsonObject) })

    private fun plainValue(v: JsonObject): JsonElement = when {
        "stringValue" in v -> v.getValue("stringValue")
        "integerValue" in v -> JsonPrimitive(v.getValue("integerValue").jsonPrimitive.content.toLongOrNull())
        "doubleValue" in v -> JsonPrimitive(v.getValue("doubleValue").jsonPrimitive.doubleOrNull)
        "booleanValue" in v -> JsonPrimitive(v.getValue("booleanValue").jsonPrimitive.booleanOrNull)
        "timestampValue" in v -> v.getValue("timestampValue")
        "mapValue" in v -> plainFields(v.getValue("mapValue").jsonObject["fields"] as? JsonObject)
        "arrayValue" in v -> JsonArray((v.getValue("arrayValue").jsonObject["values"] as? JsonArray).orEmpty().map { plainValue(it.jsonObject) })
        else -> JsonNull
    }

    /** A plain value as a Firestore value (whole numbers as integerValue). */
    fun value(element: JsonElement): JsonObject = when (element) {
        is JsonNull -> buildJsonObject { put("nullValue", JsonNull) }
        is JsonObject -> buildJsonObject { putJsonObject("mapValue") { put("fields", fields(element)) } }
        is JsonArray -> buildJsonObject { putJsonObject("arrayValue") { putJsonArray("values") { element.forEach { add(value(it)) } } } }
        is JsonPrimitive -> when {
            element.isString -> buildJsonObject { put("stringValue", element.content) }
            element.booleanOrNull != null -> buildJsonObject { put("booleanValue", element.booleanOrNull) }
            element.longOrNull != null -> buildJsonObject { put("integerValue", element.content) }
            else -> buildJsonObject { put("doubleValue", element.doubleOrNull) }
        }
    }

    /** A plain object as Firestore `fields`. */
    fun fields(plain: Map<String, JsonElement>): JsonObject = JsonObject(plain.mapValues { (_, v) -> value(v) })
}
