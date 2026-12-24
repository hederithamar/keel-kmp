package dev.keel.foundation.testing

import dev.keel.foundation.data.firestore.items
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * From here on, queries are answered from what is stored, like the real server: by collection (direct or group) and its
 * equality, list and range filters. Order and limit are not applied. For a test that goes through several repositories,
 * where writing each answer by hand ([FakeFirestore.query]) would be guessing.
 */
fun FakeFirestore.answerQueries() {
    query = { parent, body -> matching(documents, parent, body) }
}

private fun matching(documents: Map<String, JsonObject>, parent: String, body: JsonObject): List<String> {
    val query = body["structuredQuery"]?.jsonObject ?: return emptyList()
    val from = (query["from"] as? JsonArray)?.firstOrNull()?.jsonObject ?: return emptyList()
    val collection = from["collectionId"]?.jsonPrimitive?.content
    val group = from["allDescendants"]?.jsonPrimitive?.content == "true"
    return documents.filter { (path, fields) ->
        val holder = path.substringBeforeLast('/')
        val owner = holder.substringBeforeLast('/', "")
        holder.substringAfterLast('/') == collection && (group || owner == parent.trim('/')) && matches(fields, query["where"] as? JsonObject)
    }.keys.sorted()
}

private fun matches(fields: JsonObject, where: JsonObject?): Boolean {
    if (where == null) return true
    (where["compositeFilter"] as? JsonObject)?.let { all -> return (all["filters"] as JsonArray).all { matches(fields, it.jsonObject) } }
    val filter = checkNotNull(where["fieldFilter"] as? JsonObject) { "FakeFirestore.answerQueries does not know this filter: $where" }
    val value = fields[filter.getValue("field").jsonObject.getValue("fieldPath").jsonPrimitive.content] as? JsonObject ?: return false
    val wanted = filter.getValue("value").jsonObject
    return when (val op = filter.getValue("op").jsonPrimitive.content) {
        "EQUAL" -> value == wanted
        "IN" -> value in wanted.listed()
        "ARRAY_CONTAINS" -> wanted in value.listed()
        "GREATER_THAN" -> compare(value, wanted) > 0
        "GREATER_THAN_OR_EQUAL" -> compare(value, wanted) >= 0
        "LESS_THAN" -> compare(value, wanted) < 0
        "LESS_THAN_OR_EQUAL" -> compare(value, wanted) <= 0
        else -> error("FakeFirestore.answerQueries does not know the operator $op: add it here")
    }
}

private fun JsonObject.listed(): List<JsonObject> = JsonObject(mapOf("list" to this)).items("list")

private fun JsonObject.plain(): String = (values.firstOrNull() as? JsonPrimitive)?.content.orEmpty()

/** Numbers as numbers; dates and texts, as text (Firestore's dates are sorted that way). */
private fun compare(a: JsonObject, b: JsonObject): Int {
    val x = a.plain().toDoubleOrNull()
    val y = b.plain().toDoubleOrNull()
    return if (x != null && y != null) x.compareTo(y) else a.plain().compareTo(b.plain())
}
