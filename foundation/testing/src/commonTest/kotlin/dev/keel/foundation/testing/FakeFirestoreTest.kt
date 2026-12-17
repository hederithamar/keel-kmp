package dev.keel.foundation.testing

import dev.keel.foundation.data.firestore.FirestoreValue.str
import dev.keel.foundation.data.firestore.instant
import dev.keel.foundation.data.firestore.int
import dev.keel.foundation.data.firestore.string
import dev.keel.foundation.data.firestore.sub
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** The fake behaves like Firestore in what the tests use: it stores, changes by mask, deletes, reads and rejects. */
class FakeFirestoreTest {
    private val store = FakeFirestore()
    private fun fields(vararg pairs: Pair<String, String>) = JsonObject(pairs.associate { (k, v) -> k to str(v) })

    private fun update(path: String, fields: JsonObject, mask: List<String>? = null, exists: Boolean? = null, stamps: List<String> = emptyList()) = buildJsonObject {
        putJsonObject("update") { put("name", store.rest.names + path); put("fields", fields) }
        mask?.let { m -> putJsonObject("updateMask") { putJsonArray("fieldPaths") { m.forEach { add(it) } } } }
        exists?.let { putJsonObject("currentDocument") { put("exists", it) } }
        if (stamps.isNotEmpty()) putJsonArray("updateTransforms") { stamps.forEach { add(buildJsonObject { put("fieldPath", it); put("setToServerValue", "REQUEST_TIME") }) } }
    }

    @Test
    fun soloSiNoExisteYSoloSiExisteRechazanComoFirestoreYNoGuardanNadaDelGrupo() = runTest {
        store.put("users/ana", fields("name" to "Ana"))
        val conflict = assertFailsWith<ClientRequestException> {
            store.rest.commit(listOf(update("users/eva", fields("name" to "Eva")), update("users/ana", fields("name" to "Otra"), exists = false)), "t")
        }
        assertEquals(HttpStatusCode.Conflict, conflict.response.status)
        assertNull(store.fields("users/eva"))
        val missing = assertFailsWith<ClientRequestException> { store.rest.commit(listOf(update("users/luis", fields("name" to "Luis"), mask = listOf("name"), exists = true)), "t") }
        assertEquals(HttpStatusCode.NotFound, missing.response.status)
        assertTrue(store.writes.isEmpty())
    }

    @Test
    fun laMascaraLlegaDentroDeUnMapaYElServidorPoneSuHora() = runTest {
        fun entry(title: String) = buildJsonObject { putJsonObject("mapValue") { putJsonObject("fields") { put("title", str(title)) } } }
        fun shifts(id: String, title: String) = JsonObject(mapOf("shifts" to buildJsonObject { putJsonObject("mapValue") { putJsonObject("fields") { put(id, entry(title)) } } }))
        store.rest.commit(listOf(update("status/now", shifts("suc-1", "Apertura"), mask = listOf("shifts.`suc-1`"), stamps = listOf("shifts.`suc-1`.startedAt"))), "t")
        store.rest.commit(listOf(update("status/now", shifts("suc-2", "Cierre"), mask = listOf("shifts.`suc-2`"))), "t")
        val all = store.fields("status/now")!!.sub("shifts")!!
        assertEquals("Apertura", all.sub("suc-1")?.string("title"))
        assertEquals(store.now, all.sub("suc-1")?.instant("startedAt"))
        assertEquals("Cierre", all.sub("suc-2")?.string("title"))
        // A mask field that is not sent is removed.
        store.rest.commit(listOf(update("status/now", JsonObject(emptyMap()), mask = listOf("shifts.`suc-1`"))), "t")
        assertNull(store.fields("status/now")!!.sub("shifts")!!.sub("suc-1"))
    }

    @Test
    fun loEscritoQuedaGuardadoYConMascaraSoloCambiaEsosCampos() = runTest {
        store.rest.commit(listOf(update("users/ana", fields("name" to "Ana", "city" to "Puebla"))), "t")
        store.rest.commit(listOf(update("users/ana", fields("name" to "Ana L."), mask = listOf("name"))), "t")
        assertEquals("Ana L.", store.fields("users/ana")?.string("name"))
        assertEquals("Puebla", store.fields("users/ana")?.string("city"))
        assertEquals(listOf("name"), store.written("users/ana")?.mask)
        assertEquals(2, store.commits.size)
    }

    @Test
    fun seLeeUnDocumentoUnaColeccionYLoQueNoExisteDa404() = runTest {
        store.put("users/ana", fields("name" to "Ana"))
        store.put("users/ana/notes/n1", fields("text" to "Hola"))
        assertTrue("\"Ana\"" in store.rest.get("users/ana", "t").bodyAsText())
        assertTrue("users/ana/notes/n1" in store.rest.get("users/ana/notes?pageSize=10", "t").bodyAsText())
        assertEquals(HttpStatusCode.NotFound, assertFailsWith<ClientRequestException> { store.rest.get("users/eva", "t") }.response.status)
    }

    @Test
    fun borrarQuitaElDocumentoYUnRechazoNoGuardaNada() = runTest {
        store.put("users/ana", fields("name" to "Ana"))
        store.rest.delete("users/ana", "t")
        assertNull(store.fields("users/ana"))
        store.denyWrites = HttpStatusCode.Forbidden
        assertFailsWith<ClientRequestException> { store.rest.commit(listOf(update("users/eva", fields("name" to "Eva"))), "t") }
        assertNull(store.fields("users/eva"))
        assertEquals(1, store.writes.size)
    }

    @Test
    fun unaConsultaRespondeLosDocumentosQueLaPruebaElige() = runTest {
        store.put("users/ana", fields("name" to "Ana"))
        store.query = { _, _ -> listOf("users/ana", "users/no-existe") }
        val body = store.rest.runQuery(buildJsonObject { put("structuredQuery", "x") }, "t").bodyAsText()
        assertTrue("users/ana" in body && "no-existe" !in body)
    }

    @Test
    fun loQueSumaElServidorSeSumaYEmpiezaEnCero() = runTest {
        fun plus(by: Int) = buildJsonObject {
            putJsonObject("update") { put("name", store.rest.names + "requests/x"); put("fields", fields("title" to "Pedido")) }
            putJsonObject("updateMask") { putJsonArray("fieldPaths") { add("title") } }
            putJsonArray("updateTransforms") { add(dev.keel.foundation.data.firestore.FirestoreValue.increment("count", by)) }
        }
        store.rest.commit(listOf(plus(1)), "t")
        store.rest.commit(listOf(plus(2)), "t")

        assertEquals(3, store.fields("requests/x")?.int("count"))
        assertEquals(mapOf("count" to 2), store.writes.last().increments)
        assertEquals(listOf("count"), store.writes.last().transforms)
    }
}
