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
import dev.keel.foundation.testing.answerQueries
import dev.keel.foundation.testing.FakeMyBranch
import dev.keel.foundation.domain.RoleRequestState
import dev.keel.foundation.domain.RoleRequest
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

    // ---------- Requesting a role and answering ----------

    private val rita = FakeMyBranch(BranchRef("centro", "Centro viejo", "acme"), others = listOf(BranchRef("suelta", "Suelta")))
    private val asking = FirestoreRoleGrants(store.rest, FakeSession(), roles, now = { store.now }, myBranch = rita)

    private fun twoBranches() {
        store.answerQueries()
        store.put("branches/centro", fields("name" to str("Centro"), "organization" to str("acme")))
        store.put("branches/suelta", fields("name" to str("Suelta")))
    }

    private fun requested(uid: String, branch: String = "centro", state: String = "pending", kind: String = RoleKinds.STAFF, organization: String = "acme") = store.put(
        "branches/$branch/roleRequests/${uid}_$kind",
        fields(
            "uid" to str(uid), "kind" to str(kind), "name" to str(uid.replaceFirstChar { it.uppercase() }), "note" to str("Atiendo los sábados"),
            "state" to str(state), "organization" to str(organization), "branch" to str(branch), "createdAt" to time(store.now),
        ),
    )

    @Test
    fun aRoleIsRequestedInTheBranchesTheyChoseAsTheServerHasThem() = runTest {
        roles.roles = Roles()
        twoBranches()
        assertEquals(
            listOf(GrantOption(RoleKinds.STAFF, centro), GrantOption(RoleKinds.STAFF, RolePlace(RoleScope.BRANCH, "suelta", "Suelta"))),
            asking.requestable(),
        )
        // One that no longer exists is not offered, and without a branch there is nothing.
        store.documents.remove("branches/suelta")
        assertEquals(listOf("Centro"), asking.requestable().map { it.place.name })
        rita.select(null)
        assertTrue(asking.requestable().isEmpty())
    }

    @Test
    fun aRequestCarriesExactlyWhatTheRulesAdmit() = runTest {
        assertEquals(Outcome.Success(Unit), asking.request(GrantOption(RoleKinds.STAFF, centro), "  Empiezo el lunes  "))
        val write = store.written("branches/centro/roleRequests/ana_staff")!!
        assertNull(write.mask, "written whole: nothing remains of a previous one")
        assertEquals(listOf("createdAt"), write.transforms)
        // Without the branch's name: the rules do not admit it.
        assertEquals(setOf("uid", "kind", "name", "note", "state", "organization", "branch"), write.fields.keys)
        assertEquals("pending" to "Empiezo el lunes", write.fields.string("state") to write.fields.string("note"))

        // Without a note it does not go, a long one is cut, and a branch of no organization names none.
        asking.request(GrantOption(RoleKinds.STAFF, RolePlace(RoleScope.BRANCH, "suelta", "Suelta")), " ")
        assertEquals(setOf("uid", "kind", "name", "state", "branch"), store.written("branches/suelta/roleRequests/ana_staff")!!.fields.keys)
        asking.request(GrantOption(RoleKinds.STAFF, centro), "x".repeat(500))
        assertEquals(RoleRequest.NOTE_MAX, store.fields("branches/centro/roleRequests/ana_staff")?.string("note")?.length)

        store.denyWrites = HttpStatusCode.Forbidden
        assertTrue("esperar" in asking.request(GrantOption(RoleKinds.STAFF, centro), "").message().orEmpty())
    }

    @Test
    fun whatTheyRequestedIsReadWithItsPlaceAndCanBeWithdrawn() = runTest {
        twoBranches()
        requested("ana")
        requested("rita")
        val mine = asking.requests().single()
        assertEquals(RoleRequest("ana", "Ana", RoleKinds.STAFF, centro, createdAt = store.now, note = "Atiendo los sábados"), mine)

        assertEquals(Outcome.Success(Unit), asking.withdraw(mine))
        assertEquals(listOf("state"), store.writes.last().mask)
        assertEquals(RoleRequestState.WITHDRAWN, asking.requests().single().state)
    }

    @Test
    fun anOwnerReviewsPlaceByPlaceAndWhoeverOperatesTheAppAllAtOnce() = runTest {
        twoBranches()
        requested("rita")
        requested("leo", state = "rejected")
        requested("ana")
        requested("eva", branch = "suelta", organization = "")
        val options = listOf(GrantOption(RoleKinds.STAFF, centro), GrantOption(RoleKinds.OWNER, RolePlace(RoleScope.ORGANIZATION, "acme", "Acme")))

        // Their own is not for them to answer, and "owner" is not requested: it is not asked about.
        assertEquals(listOf("rita"), grants.toReview(options).map { it.uid })
        assertEquals(listOf("branches/centro:runQuery"), store.calls.filter { "runQuery" in it.path }.map { it.path })

        roles.roles = Roles(admin = true)
        store.calls.clear()
        val all = grants.toReview(options)
        assertEquals(setOf("rita" to "Centro", "eva" to "Suelta"), all.map { it.uid to it.place.name }.toSet())
        assertEquals(1, store.calls.count { "runQuery" in it.path })
        assertNull(all.single { it.uid == "eva" }.place.organization)

        assertTrue(grants.toReview(emptyList()).isEmpty())
    }

    @Test
    fun approvingGivesTheRoleAndClosesTheRequestInOneCommit() = runTest {
        twoBranches()
        requested("rita")
        val request = grants.toReview(listOf(GrantOption(RoleKinds.STAFF, centro))).single()

        assertEquals(Outcome.Success(Unit), grants.approve(request))

        val commit = store.commits.single()
        assertEquals(listOf("branches/centro/roles/rita_staff", "branches/centro/roleRequests/rita_staff"), commit.map { it.path })
        assertNull(commit[0].mask)
        assertEquals(listOf("grantedAt"), commit[0].transforms)
        assertEquals(
            listOf("rita", "staff", "Rita", "active", "ana", "request", "acme", "centro", "Centro"),
            listOf("uid", "kind", "name", "state", "grantedBy", "grantedVia", "organization", "branch", "branchName").map { commit[0].fields.string(it) },
        )
        assertEquals(listOf("state", "decidedBy", "decidedByName"), commit[1].mask)
        assertEquals(listOf("decidedAt"), commit[1].transforms)
        assertEquals("approved", store.fields("branches/centro/roleRequests/rita_staff")?.string("state"))
    }

    @Test
    fun rejectingOnlyClosesTheRequestAndOneAlreadyAnsweredSaysSo() = runTest {
        twoBranches()
        requested("rita")
        val request = grants.toReview(listOf(GrantOption(RoleKinds.STAFF, centro))).single()
        assertEquals(Outcome.Success(Unit), grants.reject(request))
        assertEquals("rejected" to "ana", store.fields("branches/centro/roleRequests/rita_staff").let { it?.string("state") to it?.string("decidedBy") })
        assertNull(store.fields("branches/centro/roles/rita_staff"))

        store.denyWrites = HttpStatusCode.Forbidden
        assertEquals("No se pudo aprobar la solicitud: ya la respondieron o la retiraron, o no tienes permiso.", grants.approve(request).message())
    }

    @Test
    fun withManyPlacesTheyAreAllOfferedNotOnlyTheFirstPage() = runTest {
        roles.roles = Roles(admin = true)
        store.answerQueries()
        repeat(260) { store.put("branches/b${it.toString().padStart(3, '0')}", fields("name" to str("Sucursal $it"))) }
        assertEquals(260, grants.options().count { it.kind == RoleKinds.STAFF })
    }
}
