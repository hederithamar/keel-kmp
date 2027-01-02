package dev.keel.foundation.data

import dev.keel.foundation.common.AppLanguage
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import com.russhwolf.settings.MapSettings
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.data.repository.FirestoreRoleGrants
import dev.keel.foundation.data.repository.FirestoreRolesRepository
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.GrantOption
import dev.keel.foundation.domain.RoleGrants
import dev.keel.foundation.domain.RoleHolding
import dev.keel.foundation.domain.RoleKinds
import dev.keel.foundation.domain.RolePlace
import dev.keel.foundation.domain.RoleScope
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.model.User
import dev.keel.foundation.domain.RoleRequestState
import dev.keel.foundation.testing.FakeMyBranch
import dev.keel.foundation.testing.FakeSession
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.http.URLProtocol
import java.net.URI
import java.net.http.HttpClient as JavaHttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.runBlocking

/**
 * What the app writes to grant, redeem and revoke roles, against the **real rules** on the Firestore
 * emulator: the same [FirestoreRoleGrants] and the same [FirestoreRolesRepository] the app uses, with no doubles.
 *
 * It only runs inside `firebase emulators:exec` (which sets `FIRESTORE_EMULATOR_HOST`); it is launched by
 * `backend/firebase/tests/run.sh`. In a normal `jvmTest` run it does nothing.
 */
class RoleGrantsEmulatorTest {
    // These tests compare whole sentences (the role catalog's and the notices'): the language is pinned.
    @BeforeTest fun inSpanish() { AppLanguage.chosen = "es" }
    @AfterTest fun backToSystemLanguage() { AppLanguage.chosen = null }

    private val host = System.getenv("FIRESTORE_EMULATOR_HOST")
    private val http = JavaHttpClient.newHttpClient()

    /** Real Firestore, but the requests go to the emulator. */
    private val client = HttpClient(OkHttp) {
        expectSuccess = true
        install(createClientPlugin("Emulator") {
            onRequest { request, _ ->
                request.url.protocol = URLProtocol.HTTP
                request.url.host = host.substringBefore(':')
                request.url.port = host.substringAfter(':').toInt()
            }
        })
    }

    /** Someone with the app open: their session, their roles and what they can grant. */
    private inner class Person(val uid: String, val name: String) {
        private val session = FakeSession(User(uid, name, "$uid@keel.test"))
        private val rest = FirestoreRest(client, AppConfig(firebaseApiKey = null, firebaseProjectId = PROJECT), object : AccessTokenProvider {
            override suspend fun accessToken() = token(uid)
        })
        val roles = FirestoreRolesRepository(rest, session, MapSettings())
        val branch = FakeMyBranch()
        val grants = FirestoreRoleGrants(rest, session, roles, myBranch = branch)
    }

    /** An unsigned token, which the emulator accepts: with the email confirmed, like someone who already signed in to the app. */
    private fun token(uid: String): String {
        val now = System.currentTimeMillis() / 1000
        fun part(json: String) = Base64.getUrlEncoder().withoutPadding().encodeToString(json.toByteArray())
        val claims = """{"iss":"https://securetoken.google.com/$PROJECT","aud":"$PROJECT","sub":"$uid","user_id":"$uid","iat":$now,"exp":${now + 3600},""" +
            """"auth_time":$now,"email":"$uid@keel.test","email_verified":true,"firebase":{"sign_in_provider":"password","identities":{}}}"""
        return part("""{"alg":"none","typ":"JWT"}""") + "." + part(claims) + "."
    }

    /** With the emulator's owner permissions (bypassing the rules): what the console does in production. */
    private fun seed(path: String, vararg fields: Pair<String, String>) =
        seedFields(path, fields.joinToString(",") { (k, v) -> """"$k":{"stringValue":"$v"}""" })

    /** The same, with the [fields] already in Firestore's format. */
    private fun seedFields(path: String, fields: String) {
        val body = """{"fields":{$fields}}"""
        val request = HttpRequest.newBuilder(URI("http://$host/v1/projects/$PROJECT/databases/(default)/documents/$path"))
            .header("Authorization", "Bearer owner").header("Content-Type", "application/json")
            .method("PATCH", HttpRequest.BodyPublishers.ofString(body)).build()
        assertEquals(200, http.send(request, HttpResponse.BodyHandlers.ofString()).statusCode(), "could not set up $path")
    }

    private fun <T> Outcome<T>.value(): T = assertIs<Outcome.Success<T>>(this, "failed: ${(this as? Outcome.Failure)?.error}").value

    private fun Outcome<*>.message(): String? = ((this as? Outcome.Failure)?.error as? AppError.Unknown)?.cause?.message

    @Test
    fun theWholeLifeOfARoleAgainstTheRealRules() {
        if (host == null) {
            println("RoleGrantsEmulatorTest: no emulator (FIRESTORE_EMULATOR_HOST), not run.")
            return
        }
        runBlocking {
            val admin = Person("emu-admin", "Admin")
            val olga = Person("emu-olga", "Olga")
            val saul = Person("emu-saul", "Saúl")
            val eva = Person("emu-eva", "Eva")
            listOf(admin, olga, saul, eva).forEach { seed("betaTesters/${it.uid}", "uid" to it.uid) }
            seed("admins/${admin.uid}", "uid" to admin.uid)
            seed("organizations/emu-acme", "name" to "Acme")
            seed("branches/emu-centro", "name" to "Centro", "organization" to "emu-acme")
            val acme = RolePlace(RoleScope.ORGANIZATION, "emu-acme", "Acme")
            val centro = RolePlace(RoleScope.BRANCH, "emu-centro", "Centro", organization = "emu-acme")

            // Whoever operates the app can grant "owner" of the organization; someone with no roles can grant nothing.
            assertTrue(admin.roles.roles().admin)
            assertTrue(GrantOption(RoleKinds.OWNER, acme) in admin.grants.options())
            assertTrue(eva.grants.options().isEmpty())
            assertEquals("No puedes dar esa función ahí.", eva.grants.invite(GrantOption(RoleKinds.STAFF, centro)).message())

            // The admin creates the owner code and Olga redeems it.
            val ownerCode = admin.grants.invite(GrantOption(RoleKinds.OWNER, acme)).value().code
            assertEquals(RoleHolding(RoleKinds.OWNER, organization = "emu-acme"), olga.grants.redeem(ownerCode).value())
            assertEquals(listOf(RoleHolding(RoleKinds.OWNER, organization = "emu-acme")), olga.roles.roles().held)
            assertEquals("Dueño de Acme", olga.grants.describe(olga.roles.roles().held.single()))

            // A code works only once.
            assertEquals("Ese código ya se usó. Pide uno nuevo.", eva.grants.redeem(ownerCode).message())

            // The owner can grant "staff" at the branch of their organization; Saúl redeems their code.
            assertEquals(setOf(GrantOption(RoleKinds.OWNER, acme), GrantOption(RoleKinds.STAFF, centro)), olga.grants.options().toSet())
            val staffCode = olga.grants.invite(GrantOption(RoleKinds.STAFF, centro)).value().code
            val staff = RoleHolding(RoleKinds.STAFF, organization = "emu-acme", branch = BranchRef("emu-centro", "Centro", "emu-acme"))
            assertEquals(staff, saul.grants.redeem(staffCode).value())
            assertEquals(listOf(staff), saul.roles.roles().held)

            // The owner sees their staff and removes them; Saúl no longer holds the role.
            val members = olga.grants.members(centro)
            assertEquals(listOf("Saúl" to RoleKinds.STAFF), members.map { it.name to it.kind })
            assertTrue(eva.grants.members(centro).isEmpty(), "whoever does not hold the place cannot see who has roles there")
            assertEquals("No se pudo quitar la función: no tienes permiso o ya no estaba vigente.", eva.grants.remove(members.single()).message())
            olga.grants.remove(members.single()).value()
            assertTrue(olga.grants.members(centro).isEmpty())
            assertTrue(saul.roles.refresh().isEmpty)

            // A code that was issued and nobody has redeemed: she sees it (the others do not), cancels it and it stops working.
            val unused = olga.grants.invite(GrantOption(RoleKinds.STAFF, centro)).value()
            assertEquals(listOf(unused.code to "Centro"), olga.grants.pending().map { it.code to it.option.place.name })
            assertTrue(eva.grants.pending().isEmpty())
            assertEquals("No pudimos cancelar el código: no tienes permiso o ya no estaba vigente.", eva.grants.cancel(unused).message())
            olga.grants.cancel(unused).value()
            assertTrue(olga.grants.pending().isEmpty())
            assertEquals("No encontramos ese código. Revisa que esté bien escrito.", eva.grants.redeem(unused.code).message())

            // Granting it again with a new code writes the same role once more.
            val again = olga.grants.invite(GrantOption(RoleKinds.STAFF, centro)).value().code
            assertEquals(staff, saul.grants.redeem(again).value())

            // And everyone can leave their own.
            saul.grants.leave(staff).value()
            assertTrue(saul.roles.roles().isEmpty)
            // Except the one that cannot be left without a handover: the only owner cannot leave and leave the organization with nobody.
            val owner = olga.roles.roles().held.single()
            assertEquals(RoleGrants.NEEDS_HANDOVER, olga.grants.leave(owner).message())
            assertEquals(listOf(owner), olga.roles.refresh().held)
            // She gives it to Eva with a code, and then she can leave it: Eva becomes the owner.
            eva.grants.redeem(olga.grants.invite(GrantOption(RoleKinds.OWNER, acme)).value().code).value()
            olga.grants.leave(owner).value()
            assertEquals(listOf(owner), eva.roles.refresh().held)
            assertEquals(RoleGrants.NEEDS_HANDOVER, eva.grants.leave(owner).message())
            assertTrue(olga.roles.roles().isEmpty)
            assertTrue(olga.grants.options().isEmpty())
        }
    }

    private companion object {
        const val PROJECT = "demo-keel"
    }

    @Test
    fun changingSomeonesRoleAgainstTheRealRules() {
        if (host == null) return
        runBlocking {
            val admin = Person("emu2-admin", "Admin")
            val olga = Person("emu2-olga", "Olga")
            val cleo = Person("emu2-cleo", "Cleo")
            val eva = Person("emu2-eva", "Eva")
            listOf(admin, olga, cleo, eva).forEach { seed("betaTesters/${it.uid}", "uid" to it.uid) }
            seed("admins/${admin.uid}", "uid" to admin.uid)
            seed("organizations/emu2-acme", "name" to "Acme")
            val acme = RolePlace(RoleScope.ORGANIZATION, "emu2-acme", "Acme")
            olga.grants.redeem(admin.grants.invite(GrantOption(RoleKinds.OWNER, acme)).value().code).value()
            // Cleo is a customer (in the app it is granted to oneself; here it is set up).
            seed("organizations/emu2-acme/roles/${cleo.uid}_client", "uid" to cleo.uid, "kind" to "client", "name" to "Cleo", "state" to "active",
                "organization" to "emu2-acme", "grantedBy" to cleo.uid, "grantedVia" to "self")
            assertEquals(listOf(RoleHolding(RoleKinds.CLIENT, organization = "emu2-acme")), cleo.roles.roles().held)

            // The owner sees her among her people and can change her to "owner"; whoever does not hold the place cannot.
            val member = olga.grants.members(acme).single { it.uid == cleo.uid }
            assertEquals(listOf(RoleKinds.OWNER), olga.grants.changes(member))
            assertTrue(eva.grants.changes(member).isEmpty())
            assertEquals("No se pudo cambiar la función: no tienes permiso o ya no estaba vigente.", eva.grants.change(member, RoleKinds.OWNER).message())
            assertEquals(listOf(RoleHolding(RoleKinds.CLIENT, organization = "emu2-acme")), cleo.roles.refresh().held)

            // She changes it: Cleo ends up with the new one and without the previous one, without having done anything.
            val changed = olga.grants.change(member, RoleKinds.OWNER).value()
            assertEquals(RoleKinds.OWNER, changed.kind)
            assertEquals(listOf(RoleHolding(RoleKinds.OWNER, organization = "emu2-acme")), cleo.roles.refresh().held)
            assertEquals(listOf(RoleKinds.OWNER), olga.grants.members(acme).filter { it.uid == cleo.uid }.map { it.kind })

            // The other owner cannot change it back (owners cannot be removed). The app does not offer it to whoever operates it either ("customer"
            // is granted by each person to themselves), but the rules do allow it: that person fixes what nobody else can.
            assertTrue(olga.grants.changes(changed).isEmpty())
            assertEquals("No se pudo cambiar la función: no tienes permiso o ya no estaba vigente.", olga.grants.change(changed, RoleKinds.CLIENT).message())
            assertTrue(admin.grants.changes(changed).isEmpty())
            admin.grants.change(changed, RoleKinds.CLIENT).value()
            assertEquals(listOf(RoleHolding(RoleKinds.CLIENT, organization = "emu2-acme")), cleo.roles.refresh().held)
        }
    }

    /** Chooses [branch] as theirs: in the app and in their profile, which is where the rules look. */
    private suspend fun Person.choose(branch: BranchRef) {
        this.branch.select(branch)
        val organization = branch.organization?.let { ""","organization":{"stringValue":"$it"}""" }.orEmpty()
        seedFields("users/$uid", """"branch":{"mapValue":{"fields":{"id":{"stringValue":"${branch.id}"},"name":{"stringValue":"${branch.name}"}$organization}}}""")
    }

    @Test
    fun requestingARoleAndAnsweringAgainstTheRealRules() {
        if (host == null) return
        runBlocking {
            val admin = Person("emu3-admin", "Admin")
            val olga = Person("emu3-olga", "Olga")
            val rita = Person("emu3-rita", "Rita")
            val leo = Person("emu3-leo", "Leo")
            listOf(admin, olga, rita, leo).forEach { seed("betaTesters/${it.uid}", "uid" to it.uid) }
            seed("admins/${admin.uid}", "uid" to admin.uid)
            seed("organizations/emu3-acme", "name" to "Acme")
            seed("branches/emu3-centro", "name" to "Centro", "organization" to "emu3-acme")
            seed("branches/emu3-suelta", "name" to "Suelta")
            val acme = RolePlace(RoleScope.ORGANIZATION, "emu3-acme", "Acme")
            val centro = BranchRef("emu3-centro", "Centro", "emu3-acme")
            olga.grants.redeem(admin.grants.invite(GrantOption(RoleKinds.OWNER, acme)).value().code).value()

            // Rita chooses her branch and requests to be staff there; before choosing, there is nothing to request.
            assertTrue(rita.grants.requestable().isEmpty())
            rita.choose(centro)
            val option = rita.grants.requestable().single()
            assertEquals(RoleKinds.STAFF to "Centro", option.kind to option.place.name)
            rita.grants.request(option, "Atiendo los sábados").value()
            assertEquals(RoleRequestState.PENDING, rita.grants.requests().single().state)
            assertTrue("esperar" in rita.grants.request(option).message().orEmpty(), "twice in a row is not possible")

            // The owner sees it, with its note; Leo, who gives nothing, does not, and cannot approve it either.
            val toOlga = olga.grants.toReview(olga.grants.options()).single()
            assertEquals(listOf("Rita", "Centro", "Atiendo los sábados"), listOf(toOlga.name, toOlga.place.name, toOlga.note))
            assertTrue(leo.grants.toReview(listOf(option)).isEmpty())
            assertTrue("no tienes permiso" in leo.grants.approve(toOlga).message().orEmpty())
            assertTrue("no tienes permiso" in rita.grants.approve(toOlga).message().orEmpty(), "nor does she approve her own")

            // She approves it: Rita has the role and there is nothing left to answer.
            olga.grants.approve(toOlga).value()
            val staff = RoleHolding(RoleKinds.STAFF, organization = "emu3-acme", branch = centro)
            assertEquals(listOf(staff), rita.roles.refresh().held)
            assertEquals(RoleRequestState.APPROVED, rita.grants.requests().single().state)
            assertTrue(rita.grants.requestable().isEmpty())
            assertTrue(olga.grants.toReview(olga.grants.options()).isEmpty())
            assertTrue("ya la respondieron" in olga.grants.reject(toOlga).message().orEmpty())

            // Leo requests it in a branch of no organization: only whoever operates the app can answer. He withdraws his first one.
            leo.choose(centro)
            leo.grants.request(leo.grants.requestable().single()).value()
            leo.grants.withdraw(leo.grants.requests().single()).value()
            assertTrue(olga.grants.toReview(olga.grants.options()).isEmpty())
            leo.choose(BranchRef("emu3-suelta", "Suelta"))
            leo.grants.request(leo.grants.requestable().single()).value()
            assertTrue(olga.grants.toReview(olga.grants.options()).isEmpty())
            val toAdmin = admin.grants.toReview(admin.grants.options()).single { it.uid == leo.uid }
            assertEquals("Suelta" to null, toAdmin.place.name to toAdmin.place.organization)
            admin.grants.reject(toAdmin).value()
            assertTrue(leo.roles.refresh().isEmpty)
            val rejected = leo.grants.requests().single { it.place.id == "emu3-suelta" }
            assertEquals(RoleRequestState.REJECTED, rejected.state)
            assertEquals(rejected.decidedAt!! + 30.days, rejected.againAt)
        }
    }
}
