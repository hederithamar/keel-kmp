package dev.keel.app.desktop

import dev.keel.feature.roles.api.RolesTags
import dev.keel.foundation.common.Texts
import dev.keel.foundation.data.firestore.FirestoreValue.map
import dev.keel.foundation.data.firestore.FirestoreValue.str
import dev.keel.foundation.data.firestore.FirestoreValue.time
import dev.keel.foundation.data.firestore.string
import dev.keel.foundation.testing.FakeFirestore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Requesting a role and answering it, as each side sees it in Profile › My roles. */
class RoleRequestTest {
    private val staffOfDowntown = "branches/centro/roles/${AppUnderTest.UID}_staff"

    private fun fields(vararg pairs: Pair<String, String>) = buildJsonObject { pairs.forEach { (k, v) -> put(k, str(v)) } }

    private fun FakeFirestore.acme() {
        put("organizations/acme", fields("name" to "Acme"))
        put("branches/centro", fields("name" to "Downtown", "organization" to "acme"))
    }

    private fun AppUnderTest.openRoles() {
        tap(text(Texts.Common.yourProfile))
        tap(text(Texts.Profile.Options.roles.uppercase()))
        waitFor(text(Texts.Roles.yours))
    }

    @Test
    fun aPersonRequestsARoleInTheirBranchAndHasItOnceApproved() = AppUnderTest.launch(setUp = {
        acme()
        val person = documents.getValue("users/${AppUnderTest.UID}")
        put("users/${AppUnderTest.UID}", JsonObject(person + ("branch" to map(fields("id" to "centro", "name" to "Downtown", "organization" to "acme")))))
    }) {
        openRoles()
        tap(id(RolesTags.REQUEST))
        type(id("roles.request-note"), "I start on Monday")
        tap(text(Texts.Roles.Request.send))
        waitFor(id(RolesTags.WITHDRAW))
        val path = "branches/centro/roleRequests/${AppUnderTest.UID}_staff"
        val request = server.fields(path)!!
        assertEquals("pending" to "I start on Monday", request.string("state") to request.string("note"))

        // On the other side they approve it; the phone still remembers that she had no role.
        server.put(path, JsonObject(request + ("state" to str("approved"))))
        server.put(staffOfDowntown, fields("uid" to AppUnderTest.UID, "kind" to "staff", "name" to "Ana", "state" to "active",
            "organization" to "acme", "branch" to "centro", "branchName" to "Downtown"))
        open()
        openRoles()
        waitFor(text("Staff at Downtown"))
        waitUntilGone(id(RolesTags.REQUEST))
    }

    @Test
    fun anOwnerApprovesWhoeverAsked() = AppUnderTest.launch(setUp = {
        acme()
        put("organizations/acme/roles/${AppUnderTest.UID}_owner", fields("uid" to AppUnderTest.UID, "kind" to "owner", "name" to "Ana", "state" to "active", "organization" to "acme"))
        put("branches/centro/roleRequests/rita_staff", JsonObject(
            fields("uid" to "rita", "kind" to "staff", "name" to "Rita", "note" to "I start on Monday", "state" to "pending", "organization" to "acme", "branch" to "centro") +
                ("createdAt" to time(now)),
        ))
    }) {
        openRoles()
        waitFor(text("I start on Monday"))
        tap(id(RolesTags.APPROVE))
        waitUntilGone(text(Texts.Roles.Review.title))
        assertEquals("active" to "request", server.fields("branches/centro/roles/rita_staff").let { it?.string("state") to it?.string("grantedVia") })
        assertEquals("approved", server.fields("branches/centro/roleRequests/rita_staff")?.string("state"))
    }
}
