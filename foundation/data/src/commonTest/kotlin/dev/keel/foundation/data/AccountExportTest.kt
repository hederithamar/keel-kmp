package dev.keel.foundation.data

import com.russhwolf.settings.MapSettings
import dev.keel.foundation.data.firestore.FirestoreValue.str
import dev.keel.foundation.data.firestore.plainFields
import dev.keel.foundation.data.repository.localExport
import kotlin.time.Instant
import dev.keel.foundation.testing.FakeSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

class AccountExportTest {
    @Test
    fun firestoreFieldsBecomeJsonAPersonCanRead() {
        val fields = buildJsonObject {
            put("name", str("Ana"))
            putJsonObject("count") { put("integerValue", "3") }
            putJsonObject("on") { put("booleanValue", true) }
            putJsonObject("when") { put("timestampValue", "2026-12-07T18:00:00Z") }
            putJsonObject("nothing") { put("nullValue", JsonNull) }
            putJsonObject("branch") { putJsonObject("mapValue") { putJsonObject("fields") { put("id", str("centro")) } } }
            putJsonObject("tags") { putJsonObject("arrayValue") { put("values", buildJsonArray { add(str("a")); add(str("b")) }) } }
            putJsonObject("empty") { putJsonObject("arrayValue") {} }
        }

        assertEquals(
            Json.parseToJsonElement(
                """{"name":"Ana","count":3,"on":true,"when":"2026-12-07T18:00:00Z","nothing":null,"branch":{"id":"centro"},"tags":["a","b"],"empty":[]}""",
            ),
            fields.plainFields(),
        )
    }

    @Test
    fun withoutAServerTheExportIsTheAccountAndWhatThisDeviceKeepsOfIt() {
        val settings = MapSettings("saved.ana" to "[1]", "saved.other" to "[2]", "theme.preference" to "Dark")
        val user = FakeSession().currentUser.value!!
        val json = Json.parseToJsonElement(localExport(user, settings, Instant.parse("2026-12-07T18:00:00Z"))).jsonObject
        assertEquals("ana@keel.test", json["account"]!!.jsonObject["email"]!!.jsonPrimitive.content)
        // What belongs to another account on the same phone and the phone's own (the theme) is not the person's.
        assertEquals(setOf("saved.ana"), (json["onThisDevice"] as JsonObject).keys)
        assertTrue("exportedAt" in json)
    }
}
