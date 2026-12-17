package dev.keel.foundation.data

import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.data.local.InMemorySecureStore
import dev.keel.foundation.data.local.ProfileLocalDataSource
import dev.keel.foundation.data.remote.ProfileAlreadyExistsException
import dev.keel.foundation.data.remote.UserProfileRemoteDataSource
import dev.keel.foundation.data.repository.DefaultUserProfileRepository
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.model.Address
import dev.keel.foundation.model.User
import dev.keel.foundation.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class DefaultUserProfileRepositoryTest {

    private val ana = User("uid-1", "Ana López", "ana@gmail.com")
    private val secure = InMemorySecureStore()
    private val session = object : SessionRepository {
        override val currentUser = MutableStateFlow<User?>(ana)
    }
    private val tokens = object : AccessTokenProvider {
        override suspend fun accessToken() = "id-token"
    }

    private class FakeFirestore : UserProfileRemoteDataSource {
        val docs = mutableMapOf<String, UserProfile>()
        var offline = false
        var raceCreate = false
        override suspend fun get(uid: String, token: String): UserProfile? {
            if (offline) throw kotlinx.io.IOException("sin red")
            return docs[uid]
        }
        override suspend fun create(profile: UserProfile, token: String) {
            if (raceCreate || profile.uid in docs) {
                docs.getOrPut(profile.uid) { profile.copy(tier = "pro") }
                throw ProfileAlreadyExistsException()
            }
            docs[profile.uid] = profile
        }
        override suspend fun setBranch(uid: String, branch: dev.keel.foundation.model.BranchRef?, token: String) {
            docs[uid] = docs.getValue(uid).copy(branch = branch)
        }

        override suspend fun setName(uid: String, name: String, token: String) {
            docs[uid] = docs.getValue(uid).copy(name = name)
        }

        override suspend fun setConsent(uid: String, consent: dev.keel.foundation.model.Consent, token: String) {
            docs[uid] = docs.getValue(uid).copy(consent = consent)
        }

        override suspend fun setStrings(uid: String, field: String, values: List<String>, token: String) {
            docs[uid] = when (field) {
                "groups" -> docs.getValue(uid).copy(groups = values)
                else -> docs.getValue(uid).copy(onboarding = values.toSet())
            }
        }
    }

    private val firestore = FakeFirestore()
    private fun repository(remote: UserProfileRemoteDataSource? = firestore) =
        DefaultUserProfileRepository(remote, ProfileLocalDataSource(secure), tokens, session)

    @Test
    fun firstSignInCreatesTheProfileFromTheLogin() = runTest {
        val result = repository().load(ana)

        assertEquals(Outcome.Success(UserProfile("uid-1", "Ana López", "ana@gmail.com")), result)
        assertEquals("Ana López", firestore.docs["uid-1"]?.name)
    }

    @Test
    fun aNewNameIsSavedInFirestoreAndTheLocalCopy() = runTest {
        val repo = repository()
        repo.load(ana)

        assertEquals(Outcome.Success(Unit), repo.setName(" Ana María López "))

        assertEquals("Ana María López", firestore.docs["uid-1"]?.name)
        assertEquals("Ana María López", repo.current()?.name)
        assertEquals("Ana María López", repository().current()?.name) // the stored copy
    }

    @Test
    fun existingProfileIsTheSourceOfTruth() = runTest {
        firestore.docs["uid-1"] = UserProfile("uid-1", "Ana", "ana@gmail.com", Address("Casa", "Reforma 123"), tier = "pro")
        val repo = repository()

        repo.load(ana)

        assertEquals("Casa", repo.current()?.address?.label)
        assertEquals("pro", repo.profile.first()?.tier)
    }

    @Test
    fun ifAnotherDeviceCreatedItFirstItIsRead() = runTest {
        firestore.raceCreate = true
        val result = repository().load(ana)
        assertEquals("pro", (result as Outcome.Success).value.tier)
    }

    @Test
    fun withoutNetworkTheLastCopyIsUsed() = runTest {
        firestore.docs["uid-1"] = UserProfile("uid-1", "Ana", "ana@gmail.com", Address("Casa", "Reforma 123"))
        repository().load(ana)

        firestore.offline = true
        val offline = repository()
        assertEquals("Casa", offline.current()?.address?.label) // copy loaded when the repository was created
        assertEquals(Outcome.Failure(AppError.Network), offline.load(ana))
        assertEquals("Casa", offline.current()?.address?.label)
    }

    @Test
    fun anotherUsersProfileIsNeverExposed() = runTest {
        val repo = repository()
        repo.load(ana)
        session.currentUser.value = User("uid-2", "Beto", "beto@gmail.com")

        assertNull(repo.current())
        assertNull(repo.profile.first())
    }

    @Test
    fun withTheFakeBackendTheProfileIsTheLoginUser() = runTest {
        val repo = repository(remote = null)
        assertIs<Outcome.Success<UserProfile>>(repo.load(ana))
        assertEquals("Ana López", repo.current()?.name)
    }

    /** Groups are stored in the profile and consent does not touch them: what is sensitive is decided by each project. */
    @Test
    fun groupsAreSavedAndConsentLeavesThemAlone() = runTest {
        val repo = repository()
        repo.load(ana)
        repo.acceptConsent("v1", sensitive = false)
        assertEquals(Outcome.Success(Unit), repo.setGroups(listOf("manana", "manana")))
        assertEquals(listOf("manana"), firestore.docs.getValue("uid-1").groups)

        repo.acceptConsent("v2", sensitive = true)
        assertEquals(listOf("manana"), repo.current()?.groups)
        assertEquals(true, repo.current()?.consent?.sensitive)
    }
}
