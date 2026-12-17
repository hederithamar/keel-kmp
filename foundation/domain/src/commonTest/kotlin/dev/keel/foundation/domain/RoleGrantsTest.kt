package dev.keel.foundation.domain

import dev.keel.foundation.model.BranchRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What each person can give and how far a role reaches, with the starter catalog. */
class RoleGrantsTest {
    private val acme = RolePlace(RoleScope.ORGANIZATION, "acme", "Acme")
    private val downtown = RolePlace(RoleScope.BRANCH, "centro", "Centro", organization = "acme")
    private val morning = RolePlace(RoleScope.GROUP, "manana", "Mañana", organization = "acme", branch = BranchRef("centro", "Centro", "acme"))

    @Test
    fun eachRoleGivesWhatTheCatalogSays() {
        fun kinds(roles: Roles) = RoleCatalog.grantableBy(roles).map { it.kind }
        assertEquals(listOf(RoleKinds.OWNER, RoleKinds.STAFF, RoleKinds.GROUP_LEAD, RoleKinds.MODERATOR), kinds(Roles(admin = true)))
        // The owner also gives "owner": that way they hand the organization to another person before leaving it (it is not left without a replacement).
        assertEquals(listOf(RoleKinds.OWNER, RoleKinds.STAFF, RoleKinds.GROUP_LEAD), kinds(Roles(held = listOf(RoleHolding(RoleKinds.OWNER, organization = "acme")))))
        assertEquals(listOf(RoleKinds.OWNER), RoleCatalog.all.filter { it.handover }.map { it.kind })
        assertEquals(listOf(RoleKinds.GROUP_LEAD), kinds(Roles(held = listOf(RoleHolding(RoleKinds.STAFF, branch = BranchRef("centro", "Centro", "acme"))))))
        assertTrue(kinds(Roles(held = listOf(RoleHolding(RoleKinds.CLIENT, organization = "acme")))).isEmpty())
        assertTrue(kinds(Roles()).isEmpty())
    }

    @Test
    fun aRoleCoversItsPlaceAndWhatIsInside() {
        val owner = RoleHolding(RoleKinds.OWNER, organization = "acme")
        val staff = RoleHolding(RoleKinds.STAFF, organization = "acme", branch = BranchRef("centro", "Centro", "acme"))
        val lead = RoleHolding(RoleKinds.GROUP_LEAD, organization = "acme", group = "manana")

        assertTrue(listOf(acme, downtown, morning).all { owner.covers(it) })
        assertFalse(owner.covers(acme.copy(id = "otra")))
        assertFalse(owner.covers(downtown.copy(organization = "otra")))

        assertFalse(staff.covers(acme))
        assertTrue(staff.covers(downtown) && staff.covers(morning))
        assertFalse(staff.covers(downtown.copy(id = "norte")))

        assertTrue(lead.covers(morning))
        assertFalse(lead.covers(downtown) || lead.covers(morning.copy(id = "tarde")))
    }

    @Test
    fun aTypedCodeIsCleanedBeforeUse() {
        assertEquals("ABCD2345", RoleGrants.clean(" abcd-2345 "))
        assertTrue("0O1I".none { it in RoleGrants.CODE_ALPHABET })
    }

    @Test
    fun aRoleIsChangedOnlyByWhoCanGiveTheNewOneAndRemoveTheOldOneThere() {
        fun kinds(roles: Roles, member: RoleMember) = RoleCatalog.changesFor(roles, member).map { it.kind }
        val owner = Roles(held = listOf(RoleHolding(RoleKinds.OWNER, organization = "acme")))
        val client = RoleMember("cleo", "Cleo", RoleKinds.CLIENT, acme)
        val coOwner = RoleMember("dora", "Dora", RoleKinds.OWNER, acme)
        val staff = RoleMember("zoe", "Zoe", RoleKinds.STAFF, downtown)

        // The owner makes a customer of their organization an owner (gives "owner" and removes "customer").
        assertEquals(listOf(RoleKinds.OWNER), kinds(owner, client))
        // But not the other way around: another owner's role is not removed by them, and nobody gives "customer" (each person gets it on their own).
        assertTrue(kinds(owner, coOwner).isEmpty())
        assertTrue(kinds(Roles(admin = true), coOwner).isEmpty())
        assertEquals(listOf(RoleKinds.OWNER), kinds(Roles(admin = true), client))
        // A branch has only one role: there is nothing to switch it to. One from another place is never offered.
        assertTrue(kinds(owner, staff).isEmpty())
        assertTrue(kinds(Roles(admin = true), staff).isEmpty())
        // Neither the owner of another organization, nor someone who holds nothing.
        assertTrue(kinds(Roles(held = listOf(RoleHolding(RoleKinds.OWNER, organization = "otra"))), client).isEmpty())
        assertTrue(kinds(Roles(), client).isEmpty())
        assertTrue(kinds(Roles(held = listOf(RoleHolding(RoleKinds.STAFF, branch = BranchRef("centro", "Centro", "acme")))), client).isEmpty())
    }
}
