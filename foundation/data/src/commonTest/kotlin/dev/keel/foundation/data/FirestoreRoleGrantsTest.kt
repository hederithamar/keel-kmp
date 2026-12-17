package dev.keel.foundation.data

import dev.keel.foundation.domain.RoleInvite
import dev.keel.foundation.common.AppLanguage
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.data.firestore.FirestoreValue.NULL
import dev.keel.foundation.data.firestore.FirestoreValue.str
import dev.keel.foundation.data.firestore.FirestoreValue.time
import dev.keel.foundation.data.firestore.string
import dev.keel.foundation.data.repository.FirestoreRoleGrants
import dev.keel.foundation.domain.GrantOption
import dev.keel.foundation.domain.RoleGrants
import dev.keel.foundation.domain.RoleHolding
import dev.keel.foundation.domain.RoleKinds
import dev.keel.foundation.domain.RoleMember
import dev.keel.foundation.domain.RolePlace
import dev.keel.foundation.domain.RoleScope
import dev.keel.foundation.domain.Roles
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.testing.FakeFirestore
import dev.keel.foundation.testing.FakeRoles
import dev.keel.foundation.testing.FakeSession
import io.ktor.http.HttpStatusCode
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Granting, redeeming and revoking roles writes what the rules require (`30-roles.rules`). Here the shape of each
 * write is checked; that the rules accept it is tested on the emulator (`RoleGrantsEmulatorTest`).
 */
class FirestoreRoleGrantsTest {
    // These tests compare whole sentences (the role catalog's and the notices'): the language is pinned.
    @BeforeTest fun inSpanish() { AppLanguage.chosen = "es" }
    @AfterTest fun backToSystemLanguage() { AppLanguage.chosen = null }

    private val store = FakeFirestore()
    private val roles = FakeRoles(Roles(held = listOf(RoleHolding(RoleKinds.OWNER, organization = "acme"))))
    private val grants = FirestoreRoleGrants(store.rest, FakeSession(), roles, now = { store.now }, random = Random(7))

    private val centro = RolePlace(RoleScope.BRANCH, "centro", "Centro", organization = "acme")

    private fun fields(vararg pairs: Pair<String, JsonObject>) = buildJsonObject { pairs.forEach { (k, v) -> put(k, v) } }

    private fun staffInvite(code: String, usedBy: String? = null, expiresInDays: Int = 3) = store.put(
        "invites/$code",
        fields(
            "kind" to str(RoleKinds.STAFF), "scope" to str("branches"), "scopeId" to str("centro"),
            "organization" to str("acme"), "branch" to str("centro"), "branchName" to str("Centro"),
            "createdBy" to str("olga"), "createdByName" to str("Olga"),
            "expiresAt" to time(store.now + expiresInDays.days), "usedBy" to (usedBy?.let(::str) ?: NULL),
        ),
    )

    private fun <T> Outcome<T>.message(): String? = ((this as? Outcome.Failure)?.error as? AppError.Unknown)?.cause?.message

    @Test
    fun anOwnerCanGiveStaffInEachBranchOfTheirOrganization() = runTest {
        store.put("branches/centro", fields("name" to str("Centro"), "organization" to str("acme")))
        store.put("branches/norte", fields("name" to str("Norte"), "organization" to str("acme")))
        store.put("groups/manana", fields("name" to str("Mañana"), "organization" to str("acme"), "branch" to str("centro")))
        store.query = { _, body -> if ("\"branches\"" in body.toString()) listOf("branches/centro", "branches/norte") else listOf("groups/manana") }

        // The organization could not be read: everything else still comes out.
        assertEquals(
            listOf(RoleKinds.STAFF to "Centro", RoleKinds.STAFF to "Norte", RoleKinds.GROUP_LEAD to "Mañana"),
            grants.options().map { it.kind to it.place.name },
        )

        // And with it, also "owner": that is how the organization passes to another person.
        store.put("organizations/acme", fields("name" to str("Acme")))
        val options = grants.options()

        assertEquals(
            listOf(RoleKinds.OWNER to "Acme", RoleKinds.STAFF to "Centro", RoleKinds.STAFF to "Norte", RoleKinds.GROUP_LEAD to "Mañana"),
            options.map { it.kind to it.place.name },
        )
        assertEquals(BranchRef("centro", "centro", "acme"), options.last().place.branch)
    }

    @Test
    fun withoutARoleThatGivesOthersThereIsNothingToGiveAndNoRequests() = runTest {
        roles.roles = Roles(held = listOf(RoleHolding(RoleKinds.CLIENT, organization = "acme")))
        assertTrue(grants.options().isEmpty())
        assertTrue(store.calls.isEmpty())
    }

    @Test
    fun anInviteSaysTheRoleItsWholePlaceAndWhoMadeIt() = runTest {
        val invite = assertIs<Outcome.Success<*>>(grants.invite(GrantOption(RoleKinds.STAFF, centro))).value as dev.keel.foundation.domain.RoleInvite

        assertEquals(RoleGrants.CODE_LENGTH, invite.code.length)
        assertTrue(invite.code.all { it in RoleGrants.CODE_ALPHABET })
        val write = store.written("invites/${invite.code}")!!
        assertEquals(true, write.mustBeNew)
        assertEquals(listOf("createdAt"), write.transforms)
        assertEquals(
            setOf("kind", "scope", "scopeId", "organization", "branch", "branchName", "createdBy", "createdByName", "expiresAt", "usedBy"),
            write.fields.keys,
        )
        assertEquals("branches", write.fields.string("scope"))
        assertEquals("centro", write.fields.string("scopeId"))
        assertEquals("ana", write.fields.string("createdBy"))
        assertEquals(NULL, write.fields["usedBy"])
        assertEquals(store.now + RoleGrants.INVITE_DAYS.days, invite.expiresAt)
    }

    @Test
    fun anInviteThatTheServerRejectsSaysSo() = runTest {
        store.denyWrites = HttpStatusCode.Forbidden
        assertEquals("No puedes dar esa función ahí.", grants.invite(GrantOption(RoleKinds.STAFF, centro)).message())
    }

    @Test
    fun redeemingWritesTheRoleAndMarksTheCodeInOneCommit() = runTest {
        staffInvite("ABCD2345")

        val result = grants.redeem("abcd-2345")

        assertEquals(
            Outcome.Success(RoleHolding(RoleKinds.STAFF, organization = "acme", branch = BranchRef("centro", "Centro", "acme"))),
            result,
        )
        val commit = store.commits.single()
        assertEquals(listOf("branches/centro/roles/ana_staff", "invites/ABCD2345"), commit.map { it.path })
        val role = commit[0]
        assertNull(role.mask, "the role is written whole: so no trace remains of one that had been revoked")
        assertEquals(listOf("grantedAt"), role.transforms)
        assertEquals(
            setOf("uid", "kind", "name", "state", "grantedBy", "grantedByName", "grantedVia", "invite", "organization", "branch", "branchName"),
            role.fields.keys,
        )
        assertEquals("olga", role.fields.string("grantedBy"))
        assertEquals("code", role.fields.string("grantedVia"))
        assertEquals("ABCD2345", role.fields.string("invite"))
        assertEquals(listOf("usedBy"), commit[1].mask)
        assertEquals(listOf("usedAt"), commit[1].transforms)
        assertEquals("ana", store.fields("invites/ABCD2345")?.string("usedBy"))
        assertEquals(1, roles.refreshed, "the stored roles are read again")
    }

    @Test
    fun aCodeThatCannotBeUsedSaysWhyAndWritesNothing() = runTest {
        staffInvite("USADO234", usedBy = "eva")
        staffInvite("VENCIDO2", expiresInDays = -1)
        store.put("invites/ACCESO22", fields("kind" to str("beta"), "usedBy" to NULL, "expiresAt" to time(store.now + 1.days)))

        assertEquals("El código tiene 8 letras y números.", grants.redeem("abc").message())
        assertEquals("No encontramos ese código. Revisa que esté bien escrito.", grants.redeem("NOEXISTE").message())
        assertEquals("Ese código ya se usó. Pide uno nuevo.", grants.redeem("USADO234").message())
        assertEquals("Ese código ya venció. Pide uno nuevo.", grants.redeem("VENCIDO2").message())
        assertEquals("Ese código es para entrar a la app, no de una función.", grants.redeem("ACCESO22").message())
        assertTrue(store.writes.isEmpty())
        assertEquals(0, roles.refreshed)
    }

    @Test
    fun leavingMarksTheRoleRevokedInsteadOfDeletingIt() = runTest {
        roles.roles = Roles(held = listOf(RoleHolding(RoleKinds.STAFF, organization = "acme", branch = BranchRef("centro", "Centro", "acme"))))
        store.put("branches/centro/roles/ana_staff", fields("uid" to str("ana"), "kind" to str("staff"), "state" to str("active")))

        assertEquals(Outcome.Success(Unit), grants.leave(roles.roles.held.single()))

        val write = store.written("branches/centro/roles/ana_staff")!!
        assertEquals(listOf("state", "revokedBy", "revokedByName"), write.mask)
        assertEquals(listOf("revokedAt"), write.transforms)
        assertEquals(false, write.mustBeNew, "requires that the role exists")
        assertEquals("revoked", store.fields("branches/centro/roles/ana_staff")?.string("state"))
        assertEquals("staff", store.fields("branches/centro/roles/ana_staff")?.string("kind"))
        assertEquals(1, roles.refreshed)
    }

    @Test
    fun aRoleThatNeedsHandoverIsNotLeftWhileYouAreTheOnlyOne() = runTest {
        fun owner(uid: String, state: String = "active") =
            store.put("organizations/acme/roles/${uid}_owner", fields("uid" to str(uid), "kind" to str("owner"), "name" to str(uid), "state" to str(state)))
        owner("ana")
        owner("antes", state = "revoked")
        store.put("organizations/acme/roles/cli_client", fields("uid" to str("cli"), "kind" to str("client"), "name" to str("Cli"), "state" to str("active")))
        store.query = { parent, _ -> store.documents.keys.filter { it.startsWith("$parent/roles/") } }

        // Alone (whoever held it before and a customer do not count): nothing is written and it says why.
        assertEquals(RoleGrants.NEEDS_HANDOVER, grants.leave(roles.roles.held.single()).message())
        assertNull(store.written("organizations/acme/roles/ana_owner"))
        assertEquals(0, roles.refreshed)

        // With another current owner it does: the write names who stays, which is what the rules check.
        owner("olga")
        assertEquals(Outcome.Success(Unit), grants.leave(roles.roles.held.single()))

        val write = store.written("organizations/acme/roles/ana_owner")!!
        assertEquals("olga", store.fields("organizations/acme/roles/ana_owner")?.string("remains"))
        assertEquals(listOf("state", "revokedBy", "revokedByName", "remains"), write.mask)
        assertEquals(listOf("revokedAt"), write.transforms)
        assertEquals(false, write.mustBeNew, "requires that the role exists")
        assertEquals("revoked", store.fields("organizations/acme/roles/ana_owner")?.string("state"))
        assertEquals("owner", store.fields("organizations/acme/roles/ana_owner")?.string("kind"))
        assertEquals(1, roles.refreshed)
    }

    @Test
    fun membersAreTheActiveRolesOfOthersInThatPlace() = runTest {
        fun role(uid: String, name: String, state: String = "active", expires: Int? = null) = store.put(
            "branches/centro/roles/${uid}_staff",
            fields(*listOfNotNull("uid" to str(uid), "kind" to str("staff"), "name" to str(name), "state" to str(state), expires?.let { "expiresAt" to time(store.now + it.days) }).toTypedArray()),
        )
        role("ana", "Ana")
        role("zoe", "Zoe")
        role("beto", "Beto")
        role("quitado", "Quitado", state = "revoked")
        role("vencido", "Vencido", expires = -1)
        store.query = { parent, _ -> store.documents.keys.filter { it.startsWith("$parent/roles/") } }

        val members = grants.members(centro)

        assertEquals(listOf("Beto", "Zoe"), members.map { it.name })

        assertEquals(Outcome.Success(Unit), grants.remove(RoleMember("zoe", "Zoe", RoleKinds.STAFF, centro)))
        assertEquals("revoked", store.fields("branches/centro/roles/zoe_staff")?.string("state"))
        assertEquals("ana", store.fields("branches/centro/roles/zoe_staff")?.string("revokedBy"))
    }

    @Test
    fun withoutNetworkItSaysSoInsteadOfFailing() = runTest {
        store.offline = true
        assertEquals(Outcome.Failure(AppError.Network), grants.redeem("ABCD2345"))
        assertEquals(Outcome.Failure(AppError.Network), grants.invite(GrantOption(RoleKinds.STAFF, centro)))
        assertTrue(grants.options().isEmpty())
        assertTrue(grants.members(centro).isEmpty())
    }

    @Test
    fun pendingCodesAreTheLiveUnusedOnesSoonestFirst() = runTest {
        staffInvite("LATER222", expiresInDays = 5)
        staffInvite("SOON2222", expiresInDays = 1)
        staffInvite("USED2222", usedBy = "saul")
        staffInvite("GONE2222", expiresInDays = -1)
        store.put("invites/BETA2222", fields("kind" to str("beta"), "createdBy" to str("ana"), "expiresAt" to time(store.now + 3.days), "usedBy" to NULL))
        store.query = { _, body -> if ("\"invites\"" in body.toString()) store.documents.keys.filter { it.startsWith("invites/") } else emptyList() }

        val pending = grants.pending()

        assertEquals(listOf("SOON2222", "LATER222"), pending.map { it.code })
        assertEquals(GrantOption(RoleKinds.STAFF, centro), pending.first().option)
        // It only asks for its own: the rules do not allow listing another person's.
        assertTrue("\"createdBy\"" in store.calls.last().body.toString() && "\"ana\"" in store.calls.last().body.toString())
    }

    @Test
    fun cancellingACodeDeletesItAndAGoneOneIsFine() = runTest {
        staffInvite("SOON2222")
        val invite = RoleInvite("SOON2222", GrantOption(RoleKinds.STAFF, centro), store.now + 3.days)

        assertTrue(grants.cancel(invite) is Outcome.Success)
        assertTrue(store.writes.last().delete)
        assertNull(store.documents["invites/SOON2222"])

        store.denyWrites = io.ktor.http.HttpStatusCode.Forbidden
        assertEquals("No pudimos cancelar el código: no tienes permiso o ya no estaba vigente.", grants.cancel(invite).message())
    }

    @Test
    fun changingARoleGivesTheNewOneAndRevokesTheOldOneInOneCommit() = runTest {
        val acme = RolePlace(RoleScope.ORGANIZATION, "acme", "Acme")
        val cleo = RoleMember("cleo", "Cleo", RoleKinds.CLIENT, acme)
        store.put("organizations/acme/roles/cleo_client", fields("uid" to str("cleo"), "kind" to str("client"), "name" to str("Cleo"), "state" to str("active")))
        assertEquals(listOf(RoleKinds.OWNER), grants.changes(cleo))
        val before = store.calls.size

        assertEquals(Outcome.Success(cleo.copy(kind = RoleKinds.OWNER)), grants.change(cleo, RoleKinds.OWNER))

        // All or nothing: a single request with both writes.
        assertEquals(1, store.calls.size - before)
        val given = store.fields("organizations/acme/roles/cleo_owner")
        assertEquals(listOf("cleo", "owner", "Cleo", "active", "ana", "change", "client", "acme"),
            listOf("uid", "kind", "name", "state", "grantedBy", "grantedVia", "replaces", "organization").map { given?.string(it) })
        assertNull(given?.string("invite"))
        val old = store.fields("organizations/acme/roles/cleo_client")
        assertEquals("revoked" to "ana", old?.string("state") to old?.string("revokedBy"))
    }

    @Test
    fun aChangeThatMakesNoSenseWritesNothingAndARejectedOneSaysSo() = runTest {
        val acme = RolePlace(RoleScope.ORGANIZATION, "acme", "Acme")
        val cleo = RoleMember("cleo", "Cleo", RoleKinds.CLIENT, acme)
        val before = store.writes.size
        // To the same one, to one from another place or to one that does not exist.
        listOf(RoleKinds.CLIENT, RoleKinds.STAFF, "jefa").forEach {
            assertEquals("No puedes cambiar esa función aquí.", grants.change(cleo, it).message())
        }
        assertEquals(before, store.writes.size)

        store.denyWrites = io.ktor.http.HttpStatusCode.Forbidden
        assertEquals("No se pudo cambiar la función: no tienes permiso o ya no estaba vigente.", grants.change(cleo, RoleKinds.OWNER).message())
    }
}
