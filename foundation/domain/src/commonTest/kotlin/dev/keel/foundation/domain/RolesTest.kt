package dev.keel.foundation.domain

import dev.keel.foundation.common.AppLanguage
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import dev.keel.foundation.model.BranchRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RolesTest {
    // These tests compare whole phrases (the role catalog's and the notices'): the language is fixed.
    @BeforeTest fun inSpanish() { AppLanguage.chosen = "es" }
    @AfterTest fun backToSystemLanguage() { AppLanguage.chosen = null }

    private val downtown = BranchRef("centro", "Centro", organization = "lili")
    private val north = BranchRef("norte", "Norte", organization = "lili")
    private val foreign = BranchRef("otra", "Otra", organization = "rival")

    private val owner = Roles(held = listOf(RoleHolding(RoleKinds.OWNER, organization = "lili")))
    private val staff = Roles(held = listOf(RoleHolding(RoleKinds.STAFF, branch = downtown)))
    private val lead = Roles(held = listOf(RoleHolding(RoleKinds.GROUP_LEAD, branch = downtown, group = "manana")))

    @Test
    fun theCatalogIsConsistent() {
        val kinds = RoleCatalog.all.map { it.kind }
        assertEquals(kinds.distinct(), kinds)
        RoleCatalog.all.forEach { role ->
            assertTrue(Permissions.all.containsAll(role.permissions), "${role.kind} brings a permission that does not exist")
            assertTrue(role.permissions.none { it in RoleCatalog.adminOnly }, "${role.kind} brings an admin-only permission")
            (role.grantedBy + role.revokedBy).forEach { assertTrue(it in RoleActors.all || it in kinds, "${role.kind}: «$it» is nobody") }
        }
        assertTrue(Permissions.all.containsAll(RoleCatalog.adminOnly))
        assertEquals(listOf(RoleKinds.OWNER, RoleKinds.STAFF, RoleKinds.GROUP_LEAD, RoleKinds.MODERATOR, RoleKinds.CLIENT), kinds)
    }

    @Test
    fun theAdminCanDoEverythingEverywhere() {
        val admin = Roles(admin = true)
        Permissions.all.forEach { assertTrue(admin.can(it), it) }
        assertTrue(admin.reach(Permissions.NOTICE_PUBLISH).everywhere)
    }

    @Test
    fun whatIsAdminOnlyNotEvenTheOwnerHas() {
        RoleCatalog.adminOnly.forEach { assertFalse(owner.can(it, organization = "lili"), it) }
    }

    @Test
    fun theOwnerCanInTheirWholeOrganization() {
        assertTrue(owner.can(Permissions.ORG_EDIT, organization = "lili"))
        assertTrue(owner.can(Permissions.BRANCH_EDIT, organization = "lili", branch = "centro"))
        assertTrue(owner.can(Permissions.GROUP_LEAD, organization = "lili", branch = "norte", group = "tarde"))
        assertFalse(owner.can(Permissions.ORG_EDIT, organization = "rival"))
        // Without saying which organization the branch belongs to, it cannot be known to be theirs.
        assertFalse(owner.can(Permissions.BRANCH_EDIT, branch = "centro"))
    }

    @Test
    fun staffCanOnlyInTheirBranchAndItsGroups() {
        assertTrue(staff.can(Permissions.BRANCH_EDIT, organization = "lili", branch = "centro"))
        assertTrue(staff.can(Permissions.GROUP_LEAD, branch = "centro", group = "manana"))
        assertFalse(staff.can(Permissions.BRANCH_EDIT, organization = "lili", branch = "norte"))
        assertFalse(staff.can(Permissions.ORG_EDIT, organization = "lili"))
        assertFalse(staff.can(Permissions.BRANCH_OPEN, organization = "lili", branch = "centro"))
    }

    @Test
    fun theGroupLeadCanOnlyInTheirGroup() {
        assertTrue(lead.can(Permissions.GROUP_LEAD, branch = "centro", group = "manana"))
        assertFalse(lead.can(Permissions.GROUP_LEAD, branch = "centro", group = "tarde"))
        // The same group name in another branch is another group.
        assertFalse(lead.can(Permissions.GROUP_LEAD, branch = "norte", group = "manana"))
        assertFalse(lead.can(Permissions.NOTICE_PUBLISH, branch = "centro", group = "manana"))
    }

    @Test
    fun theCustomerCannotAdministerAnything() {
        val client = Roles(held = listOf(RoleHolding(RoleKinds.CLIENT, organization = "lili")))
        Permissions.all.forEach { assertFalse(client.can(it, organization = "lili", branch = "centro"), it) }
        assertTrue(client.reach(Permissions.NOTICE_PUBLISH).isEmpty)
    }

    @Test
    fun reachGathersEachRolesPlaces() {
        val roles = Roles(
            held = listOf(
                RoleHolding(RoleKinds.OWNER, organization = "lili"),
                RoleHolding(RoleKinds.STAFF, branch = north),
                RoleHolding(RoleKinds.STAFF, branch = foreign),
                RoleHolding(RoleKinds.GROUP_LEAD, branch = downtown, group = "manana"),
            ),
        )
        val publish = roles.reach(Permissions.NOTICE_PUBLISH)
        assertEquals(listOf("lili"), publish.organizations)
        assertEquals(listOf(north, foreign), publish.managed)
        assertEquals("personal", publish.branches.first().role)
        assertTrue(publish.groups.isEmpty())
        assertTrue(publish.picksBranch)
        assertFalse(publish.picksOrganization)

        assertEquals(listOf(GroupReach("manana", downtown)), roles.reach(Permissions.GROUP_LEAD).groups)
        assertEquals(listOf("lili"), roles.organizations(RoleKinds.OWNER))
        assertEquals(listOf(north, foreign), roles.branches(RoleKinds.STAFF))
    }

    @Test
    fun anAppRoleCountsEverywhereButOnlyForWhatItBrings() {
        val moderator = Roles(held = listOf(RoleHolding(RoleKinds.MODERATOR)))
        assertTrue(moderator.can(Permissions.CONTENT_HIDE))
        assertTrue(moderator.can(Permissions.CONTENT_HIDE, organization = "rival", branch = "otra", group = "tarde"))
        assertFalse(moderator.can(Permissions.ORG_EDIT, organization = "lili"))
        assertTrue(moderator.reach(Permissions.CONTENT_HIDE).everywhere)
        assertTrue(moderator.reach(Permissions.NOTICE_PUBLISH).isEmpty)
        assertEquals("Moderación de la app", RoleCatalog.of(RoleKinds.MODERATOR)!!.describe())
        val app = RolePlace(RoleScope.APP, RoleScope.APP_ID, "Keel")
        assertTrue(RoleHolding(RoleKinds.MODERATOR).covers(app))
        assertFalse(RoleHolding(RoleKinds.OWNER, organization = "lili").covers(app))
    }

    @Test
    fun eachRoleIsDescribedWithItsPlace() {
        assertEquals("Dueño de Uñas Lili", RoleCatalog.of(RoleKinds.OWNER)!!.describe(organization = "Uñas Lili"))
        assertEquals("Personal de Centro", RoleCatalog.of(RoleKinds.STAFF)!!.describe(branch = "Centro"))
        assertEquals("Responsable de un grupo", RoleCatalog.of(RoleKinds.GROUP_LEAD)!!.describe())
        assertTrue(RoleCatalog.of(RoleKinds.STAFF)!!.needsBranch)
        assertTrue(RoleCatalog.of(RoleKinds.GROUP_LEAD)!!.needsGroup)
    }
}
