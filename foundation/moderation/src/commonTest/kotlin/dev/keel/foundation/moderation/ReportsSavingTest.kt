package dev.keel.foundation.moderation

import dev.keel.foundation.data.firestore.FirestoreValue
import dev.keel.foundation.common.Texts
import dev.keel.foundation.model.ContentKind
import dev.keel.foundation.data.firestore.string
import dev.keel.foundation.data.firestore.sub
import dev.keel.foundation.testing.FakeFirestore
import dev.keel.foundation.testing.FakeProfiles
import dev.keel.foundation.testing.FakeSession
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Reporting, handling a report and the trash: what is written and what goes together (removing the content and
 * closing its reports happen in a single step; the rules require this). No network, with [FakeFirestore].
 */
class ReportsSavingTest {
    private val store = FakeFirestore()
    private val session = FakeSession()
    private val trash = TrashRemote(store.rest, session, session, FakeProfiles())
    private val reports = ReportsRemote(store.rest, session, session, FakeProfiles(), trash)

    private fun doc(vararg fields: Pair<String, JsonObject>) = buildJsonObject { fields.forEach { (k, v) -> put(k, v) } }

    private fun item(kind: String, path: String, vararg reporters: String): ReportedItem {
        val list = reporters.map { uid ->
            val id = ReportsRemote.reportId(uid, path)
            store.put("reports/$id", doc("status" to FirestoreValue.str("pending")))
            ContentReport(id, kind, path, "Garage sale", "Luis", "luis", ReportReason.Spam, null, Instant.parse("2026-12-07T10:00:00Z"))
        }
        return ReportedItem(path, list)
    }

    private fun closed(uid: String, path: String) = assertNotNull(store.fields("reports/" + ReportsRemote.reportId(uid, path)))

    // ---------- Reporting ----------

    @Test
    fun reportingStoresWhatItIsWhoAndWhyOncePerPerson() = runTest {
        val target = ReportTarget.notice("n1", "Garage sale", "Luis · Downtown", "luis")
        reports.report(target, ReportReason.Spam, "  Not from this branch  ")

        val write = store.writes.single()
        assertEquals("reports/ana_notices_n1", write.path)
        assertEquals(true, write.mustBeNew)
        assertEquals(listOf("createdAt"), write.transforms)
        assertEquals(ContentKind.NOTICE, write.fields.string("kind"))
        assertEquals("notices/n1", write.fields.string("targetPath"))
        assertEquals("Garage sale", write.fields.string("title"))
        assertEquals("luis", write.fields.string("authorUid"))
        assertEquals("spam", write.fields.string("reason"))
        assertEquals("Not from this branch", write.fields.string("note"))
        assertEquals("ana", write.fields.string("reporterUid"))
        assertEquals("pending", write.fields.string("status"))

        // The same again: it counts as sent and does not overwrite the first one.
        reports.report(target, ReportReason.Other, "")
        assertEquals(1, store.writes.size)
        assertEquals("spam", store.fields("reports/ana_notices_n1")?.string("reason"))
    }

    @Test
    fun withoutANoteItIsNotStoredAndIfItWasRemovedItSaysSo() = runTest {
        val target = ReportTarget("post", "posts/p1", "Promotion", "Luis", "luis")
        reports.report(target, ReportReason.False, "   ")
        assertFalse("note" in store.writes.single().fields)

        store.denyWrites = HttpStatusCode.Forbidden
        val e = assertFailsWith<ReportException> { reports.report(ReportTarget("post", "posts/p2", "Another", "Luis", "luis"), ReportReason.False, "") }
        assertEquals(Texts.Moderation.Errors.alreadyRemoved, e.message)
    }

    // ---------- Handling ----------

    @Test
    fun removingANoticeSendsItToTheTrashAndClosesAllItsReportsTogether() = runTest {
        store.put("notices/n1", doc("title" to FirestoreValue.str("Garage sale"), "text" to FirestoreValue.str("Saturday")))
        reports.remove(item(ContentKind.NOTICE, "notices/n1", "beto", "caro"))

        val commit = store.commits.single()
        assertEquals(listOf("trash/notices~n1", "notices/n1", "reports/beto_notices_n1", "reports/caro_notices_n1"), commit.map { it.path })
        assertNull(store.fields("notices/n1"))
        val copy = assertNotNull(store.fields("trash/notices~n1"))
        assertEquals("notices/n1", copy.string("path"))
        assertEquals(ContentKind.NOTICE, copy.string("kind"))
        assertEquals("Saturday", copy.sub("data")?.string("text"))
        assertEquals("ana", copy.string("removedBy"))
        assertEquals(Texts.Moderation.Content.removedOnReport, copy.string("where"))
        listOf("beto", "caro").forEach { uid ->
            val report = closed(uid, "notices/n1")
            assertEquals("removed", report.string("status"))
            assertEquals("ana", report.string("resolvedBy"))
            assertEquals("Ana López", report.string("resolvedByName"))
            assertTrue("resolvedAt" in report)
        }
    }

    @Test
    fun ifItWasAlreadyGoneItOnlyClosesTheReports() = runTest {
        reports.remove(item(ContentKind.NOTICE, "notices/n1", "beto"))

        assertEquals(listOf("reports/beto_notices_n1"), store.commits.single().map { it.path })
        assertEquals("removed", closed("beto", "notices/n1").string("status"))
    }

    @Test
    fun aProjectTypeAlsoGoesToTheTrashWithItsCollectionAsTheKind() = runTest {
        store.put("posts/p1", doc("title" to FirestoreValue.str("Promotion")))
        reports.remove(item("post", "posts/p1", "beto"))

        assertEquals(listOf("trash/posts~p1", "posts/p1", "reports/beto_posts_p1"), store.commits.single().map { it.path })
        assertNull(store.fields("posts/p1"))
        val copy = assertNotNull(store.fields("trash/posts~p1"))
        assertEquals("posts", copy.string("kind"))
        assertEquals("Promotion", copy.sub("data")?.string("title"))
        assertEquals("removed", closed("beto", "posts/p1").string("status"))
    }

    @Test
    fun dismissingClosesWithoutTouchingTheContent() = runTest {
        store.put("notices/n1", doc("title" to FirestoreValue.str("Garage sale")))
        reports.dismiss(item(ContentKind.NOTICE, "notices/n1", "beto"))

        assertNotNull(store.fields("notices/n1"))
        assertEquals("dismissed", closed("beto", "notices/n1").string("status"))
    }

    @Test
    fun ifSomeoneElseAlreadyHandledItItSaysSoAndNothingIsLeftHalfDone() = runTest {
        store.put("notices/n1", doc("title" to FirestoreValue.str("Garage sale")))
        val item = item(ContentKind.NOTICE, "notices/n1", "beto")
        store.denyWrites = HttpStatusCode.Forbidden

        val e = assertFailsWith<ReportException> { reports.remove(item) }
        assertEquals(Texts.Moderation.Errors.alreadyHandled, e.message)
        assertNotNull(store.fields("notices/n1"))
        assertEquals("pending", closed("beto", "notices/n1").string("status"))
    }

    // ---------- The trash ----------

    private suspend fun trashed(): TrashItem {
        store.put("notices/n1", doc("title" to FirestoreValue.str("Garage sale"), "text" to FirestoreValue.str("Saturday")))
        trash.remove("notices/n1", "Garage sale", "Downtown")
        return TrashItem("notices/n1", ContentKind.NOTICE, "Garage sale", "Downtown", store.now, "Ana López")
    }

    @Test
    fun restoringPutsItBackIdenticalAndTakesItOutOfTheTrashTogether() = runTest {
        val item = trashed()
        trash.restore(item)

        val (back, gone) = store.commits.last()
        assertEquals("notices/n1", back.path)
        assertEquals(true, back.mustBeNew)
        assertTrue(gone.delete && gone.path == "trash/notices~n1")
        assertEquals(setOf("notices/n1"), store.documents.keys)
        assertEquals("Saturday", store.fields("notices/n1")?.string("text"))
    }

    @Test
    fun ifAnotherOneIsAlreadyInItsPlaceItIsNotRestoredAndTheCopyIsNotLost() = runTest {
        val item = trashed()
        store.put("notices/n1", doc("title" to FirestoreValue.str("A new one")))

        val e = assertFailsWith<TrashException> { trash.restore(item) }
        assertEquals(Texts.Moderation.Trash.taken, e.message)
        assertEquals("A new one", store.fields("notices/n1")?.string("title"))
        assertNotNull(store.fields("trash/notices~n1"))
    }

    @Test
    fun deletingPermanentlyOnlyRemovesTheCopy() = runTest {
        val item = trashed()
        trash.purge(item)
        assertTrue(store.documents.isEmpty())

        assertFailsWith<TrashException> { trash.restore(item) }
    }
}
