package dev.keel.foundation.domain

import dev.keel.foundation.model.BranchRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest

/** Who can request what, and when again, with the starter catalog. */
class RoleRequestTest {
    private val acme = RolePlace(RoleScope.ORGANIZATION, "acme", "Acme")
    private val downtown = RolePlace(RoleScope.BRANCH, "centro", "Centro", organization = "acme")
    private val asked = Instant.parse("2027-01-01T10:00:00Z")
    private val request = RoleRequest("rita", "Rita", RoleKinds.STAFF, downtown, createdAt = asked)

    @Test
    fun onlyWhatTheCatalogLetsAndOnlyInItsScope() {
        fun kinds(roles: Roles, place: RolePlace) = RoleCatalog.requestableAt(roles, place).map { it.kind }
        assertEquals(listOf(RoleKinds.STAFF), kinds(Roles(), downtown))
        assertTrue(kinds(Roles(), acme).isEmpty())
        // A customer can want to work there; whoever already does, or can give that role, has nothing to request.
        assertEquals(listOf(RoleKinds.STAFF), kinds(Roles(held = listOf(RoleHolding(RoleKinds.CLIENT, organization = "acme"))), downtown))
        assertTrue(kinds(Roles(held = listOf(RoleHolding(RoleKinds.STAFF, branch = BranchRef("centro", "Centro", "acme")))), downtown).isEmpty())
        assertTrue(kinds(Roles(held = listOf(RoleHolding(RoleKinds.OWNER, organization = "acme"))), downtown).isEmpty())
        assertTrue(kinds(Roles(admin = true), downtown).isEmpty())
        // The staff of another branch, or the owner of another organization, can.
        assertEquals(listOf(RoleKinds.STAFF), kinds(Roles(held = listOf(RoleHolding(RoleKinds.STAFF, branch = BranchRef("norte", "Norte", "acme")))), downtown))
        assertEquals(listOf(RoleKinds.STAFF), kinds(Roles(held = listOf(RoleHolding(RoleKinds.OWNER, organization = "otra"))), downtown))
        // And a branch of no organization has no owner who is left out.
        assertEquals(listOf(RoleKinds.STAFF), kinds(Roles(), downtown.copy(organization = null)))
    }

    @Test
    fun requestingAgainWaitsAndLongerAfterARejection() {
        assertNull(request.againAt)
        assertEquals(asked + 1.days, request.copy(state = RoleRequestState.WITHDRAWN).againAt)
        assertEquals(asked + 1.days, request.copy(state = RoleRequestState.APPROVED, decidedAt = asked + 5.days).againAt)
        // It counts from when it was rejected, not from when it was requested.
        assertEquals(asked + 35.days, request.copy(state = RoleRequestState.REJECTED, decidedAt = asked + 5.days).againAt)
    }

    @Test
    fun manyAreAskedForAFewAtATimeAndInOrder() = runTest {
        var together = 0
        var most = 0
        val answers = (1..20).toList().mapAtOnce(atOnce = 8) {
            together++
            most = maxOf(most, together)
            delay((21 - it).milliseconds)
            together--
            it * 2
        }
        assertEquals((1..20).map { it * 2 }, answers)
        assertEquals(8, most)
        assertTrue(currentTime < (1..20).sum(), "one by one would take the sum")
    }
}
