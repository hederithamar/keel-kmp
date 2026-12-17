package dev.keel.foundation.data.firestore

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonElement
import dev.keel.foundation.common.attempt
import kotlin.time.Instant
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/*
 * The fields of a Firestore document, one by one: write them (`str("x")` → { "stringValue": "x" }) and read them
 * from their `fields` (`fields.string("title")`). It is the only place that knows the names `stringValue`, `integerValue`…
 * To turn a whole document into plain JSON and back, see [Firestore].
 */

/** Write: each function builds a Firestore value. They are imported individually (`FirestoreValue.str`). */
object FirestoreValue {
    fun str(value: String): JsonObject = buildJsonObject { put("stringValue", value) }

    /** Firestore sends and receives integers as text. */
    fun int(value: Int): JsonObject = buildJsonObject { put("integerValue", value.toString()) }

    fun int(value: Long): JsonObject = buildJsonObject { put("integerValue", value.toString()) }

    fun double(value: Double): JsonObject = buildJsonObject { put("doubleValue", value) }

    /** A field that is empty on purpose (different from missing). */
    val NULL: JsonObject = buildJsonObject { put("nullValue", JsonNull) }

    fun bool(value: Boolean): JsonObject = buildJsonObject { put("booleanValue", value) }

    fun time(value: Instant): JsonObject = buildJsonObject { put("timestampValue", value.toString()) }

    /** A map: [fields] are already Firestore values. */
    fun map(fields: JsonObject): JsonObject = buildJsonObject { putJsonObject("mapValue") { put("fields", fields) } }

    /** A list of Firestore values. */
    fun list(values: List<JsonObject>): JsonObject =
        buildJsonObject { putJsonObject("arrayValue") { putJsonArray("values") { values.forEach { add(it) } } } }

    /** In a `commit` (`updateTransforms`): adds [by] to [field] on the server (without reading it first). */
    fun increment(field: String, by: Int): JsonObject =
        buildJsonObject { put("fieldPath", field); putJsonObject("increment") { put("integerValue", by.toString()) } }

    /** In a `commit` (`updateTransforms`): makes [field] take the server time. */
    fun serverTime(field: String): JsonObject = buildJsonObject { put("fieldPath", field); put("setToServerValue", "REQUEST_TIME") }
}

// ---------- Read (over the `fields` of a document or a map) ----------

private fun JsonObject.raw(key: String, type: String): String? = (this[key] as? JsonObject)?.get(type)?.jsonPrimitive?.contentOrNull

fun JsonObject.string(key: String): String? = raw(key, "stringValue")

fun JsonObject.int(key: String): Int? = raw(key, "integerValue")?.toIntOrNull()

fun JsonObject.long(key: String): Long? = raw(key, "integerValue")?.toLongOrNull()

/** A number with or without decimals (Firestore stores 19 as an integer and 19.5 as a double). */
fun JsonObject.double(key: String): Double? = (raw(key, "doubleValue") ?: raw(key, "integerValue"))?.toDoubleOrNull()

fun JsonObject.bool(key: String): Boolean? = (this[key] as? JsonObject)?.get("booleanValue")?.jsonPrimitive?.booleanOrNull

/** The date as it comes ("2026-12-07T18:00:00Z"). */
fun JsonObject.timestamp(key: String): String? = raw(key, "timestampValue")

/** The date as an instant; null if missing or not understood. */
fun JsonObject.instant(key: String): Instant? = timestamp(key)?.let { attempt { Instant.parse(it) }.getOrNull() }

/** A loose value (from a list) as an integer; null if it is not one. */
fun JsonObject.asInt(): Int? = this["integerValue"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()

/** A loose value (from a list) as text; null if it is not one. */
fun JsonObject.asString(): String? = this["stringValue"]?.jsonPrimitive?.contentOrNull

/** The `fields` of a value that is a map (`{ "mapValue": { "fields": … } }`); null if it is not. */
fun JsonObject.asMap(): JsonObject? = (this["mapValue"] as? JsonObject)?.let { it["fields"] as? JsonObject ?: JsonObject(emptyMap()) }

/** The `fields` of a map inside the document. */
fun JsonObject.sub(key: String): JsonObject? =
    ((this[key] as? JsonObject)?.get("mapValue") as? JsonObject)?.let { it["fields"] as? JsonObject ?: JsonObject(emptyMap()) }

/** The (Firestore) values of a list; empty if there are none. */
fun JsonObject.items(key: String): List<JsonObject> =
    (((this[key] as? JsonObject)?.get("arrayValue") as? JsonObject)?.get("values") as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }

/** The strings of a list of strings; null if the field is not a list with values. */
fun JsonObject.strings(key: String): List<String>? =
    (((this[key] as? JsonObject)?.get("arrayValue") as? JsonObject)?.get("values") as? JsonArray)
        ?.mapNotNull { (it as? JsonObject)?.asString() }

// ---------- To simple JSON (to hand the person their data) ----------

/** A document's `fields` as simple JSON: `{"name": {"stringValue": "Ana"}}` → `{"name": "Ana"}`. */
fun JsonObject.plainFields(): JsonObject = JsonObject(mapValues { (_, value) -> plainValue(value) })

private fun plainValue(value: JsonElement): JsonElement {
    val typed = (value as? JsonObject)?.entries?.singleOrNull() ?: return value
    return when (typed.key) {
        "integerValue" -> typed.value.jsonPrimitive.contentOrNull?.toLongOrNull()?.let(::JsonPrimitive) ?: typed.value
        "mapValue" -> ((typed.value as? JsonObject)?.get("fields") as? JsonObject)?.plainFields() ?: JsonObject(emptyMap())
        "arrayValue" -> JsonArray(((typed.value as? JsonObject)?.get("values") as? JsonArray).orEmpty().map(::plainValue))
        "nullValue" -> JsonNull
        // Text, booleans, decimals, dates and references: as they come.
        else -> typed.value
    }
}
