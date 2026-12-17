package dev.keel.foundation.data.firestore

import dev.keel.foundation.data.firestore.FirestoreValue.bool
import dev.keel.foundation.data.firestore.FirestoreValue.int
import dev.keel.foundation.data.firestore.FirestoreValue.list
import dev.keel.foundation.data.firestore.FirestoreValue.map
import dev.keel.foundation.data.firestore.FirestoreValue.serverTime
import dev.keel.foundation.data.firestore.FirestoreValue.str
import dev.keel.foundation.data.firestore.FirestoreValue.time
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

class FirestoreFieldsTest {
    private val at = Instant.parse("2026-12-07T18:00:00Z")

    @Test
    fun whatIsWrittenIsReadBack() {
        val fields = buildJsonObject {
            put("title", str("Inventario"))
            put("organization", int(7))
            put("big", int(5_000_000_000L))
            put("urgent", bool(true))
            put("endsAt", time(at))
            put("audience", map(buildJsonObject { put("kind", str("organization")) }))
            put("tags", list(listOf(str("a"), str("b"))))
        }
        assertEquals("Inventario", fields.string("title"))
        assertEquals(7, fields.int("organization"))
        assertEquals(5_000_000_000L, fields.long("big"))
        assertEquals(7.0, fields.double("organization"))
        assertEquals(true, fields.bool("urgent"))
        assertEquals(at, fields.instant("endsAt"))
        assertEquals("2026-12-07T18:00:00Z", fields.timestamp("endsAt"))
        assertEquals("organization", fields.sub("audience")?.string("kind"))
        assertEquals(listOf("a", "b"), fields.items("tags").map { it.asString() })
        assertEquals(listOf("a", "b"), fields.strings("tags"))
        assertEquals(listOf(1, 2), buildJsonObject { put("days", list(listOf(int(1), int(2)))) }.items("days").map { it.asInt() })
        assertNull(fields.strings("title"))
        assertEquals("organization", fields["audience"]?.jsonObject?.asMap()?.string("kind"))
        assertEquals(FirestoreValue.NULL.toString(), """{"nullValue":null}""")
        assertEquals("""{"fieldPath":"count","increment":{"integerValue":"-1"}}""", FirestoreValue.increment("count", -1).toString())
        assertEquals(19.5, buildJsonObject { put("lat", FirestoreValue.double(19.5)) }.double("lat"))
    }

    @Test
    fun whatIsMissingOrOfAnotherTypeIsNull() {
        val fields = Json.parseToJsonElement(
            """{"n":{"integerValue":"x"},"when":{"timestampValue":"yesterday"},"title":{"integerValue":"3"},"empty":{"mapValue":{}},"odd":"text"}""",
        ).jsonObject
        assertNull(fields.string("nope"))
        assertNull(fields.string("title"))
        assertNull(fields.int("n"))
        assertNull(fields.instant("when"))
        assertNull(fields.string("odd"))
        assertNull(fields.sub("title"))
        assertEquals(JsonObject(emptyMap()), fields.sub("empty"))
        assertEquals(emptyList(), fields.items("nope"))
    }

    @Test
    fun serverTimeIsATransform() {
        assertEquals("""{"fieldPath":"createdAt","setToServerValue":"REQUEST_TIME"}""", serverTime("createdAt").toString())
        assertEquals("""{"integerValue":"7"}""", int(7).toString())
    }
}
