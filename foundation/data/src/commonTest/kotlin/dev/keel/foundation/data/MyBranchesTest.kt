package dev.keel.foundation.data

import dev.keel.foundation.common.Outcome
import dev.keel.foundation.data.local.InMemorySecureStore
import dev.keel.foundation.data.local.ProfileLocalDataSource
import dev.keel.foundation.data.repository.DefaultUserProfileRepository
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.data.repository.DefaultMyBranchRepository
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.UserProfileRepository
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.model.User
import dev.keel.foundation.model.UserProfile
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** My branches: the principal, up to 3 others they also attend and which one they are viewing (on the phone only). */
class MyBranchesTest {
    private val centro = BranchRef("suc-7", "Centro", "org-12")
    private val norte = BranchRef("suc-1", "Norte", "org-4")
    private val user = MutableStateFlow<User?>(User("ana", "Ana", "ana@keel.dev"))
    private val profile = MutableStateFlow<UserProfile?>(UserProfile("ana", "Ana", "ana@keel.dev"))
    private val profiles = object : UserProfileRepository {
        override val profile = this@MyBranchesTest.profile
        override fun current() = profile.value
        override suspend fun load(user: User) = Outcome.Success(profile.value!!)
        override suspend fun setBranch(branch: BranchRef?): Outcome<Unit> {
            profile.value = profile.value?.copy(branch = branch); return Outcome.Success(Unit)
        }
        override suspend fun setOtherBranches(branches: List<BranchRef>): Outcome<Unit> {
            profile.value = profile.value?.copy(otherBranches = branches); return Outcome.Success(Unit)
        }
    }
    private val repo = DefaultMyBranchRepository(profiles, object : SessionRepository { override val currentUser = user }, MapSettings())

    @Test
    fun addViewSwapAndLeave() = runTest {
        // Without a principal, the first one added is the principal.
        repo.addOther(centro)
        assertEquals(centro, repo.current())
        repo.addOther(norte)
        assertEquals(listOf(norte), repo.otherBranchesNow())

        // Viewing Norte does not change the principal.
        repo.view(norte.id)
        assertEquals(norte, repo.viewing.first())
        assertEquals(centro, repo.current())

        // Norte becomes principal; Centro stays as "also attends".
        repo.makePrincipal(norte.id)
        assertEquals(norte, repo.current())
        assertEquals(listOf(centro), repo.otherBranchesNow())

        // Removing the one being viewed returns to the principal.
        repo.view(centro.id)
        repo.removeOther(centro.id)
        assertEquals(emptyList(), repo.otherBranchesNow())
        assertEquals(norte, repo.viewingNow())
    }

    @Test
    fun atMostThreeBesidesThePrincipal() = runTest {
        repo.addOther(centro)
        (1..3).forEach { repo.addOther(BranchRef("suc-x$it", "Sucursal $it", "org-1")) }
        assertIs<Outcome.Failure>(repo.addOther(norte))
        assertEquals(3, repo.otherBranchesNow().size)
    }

    @Test
    fun anotherAccountDoesNotSeeWhatTheFirstWasViewing() = runTest {
        repo.addOther(centro)
        repo.addOther(norte)
        repo.view(norte.id)
        user.value = User("beto", "Beto", "beto@keel.dev")
        profile.value = UserProfile("beto", "Beto", "beto@keel.dev", branch = centro, otherBranches = listOf(norte))
        assertEquals(centro, repo.viewingNow())
    }

    /** With the real profile repository (no server), which is the one that used to remove the principal from the list. */
    private fun realRepo(settings: MapSettings = MapSettings()): Pair<DefaultMyBranchRepository, DefaultUserProfileRepository> {
        val session = object : SessionRepository { override val currentUser = user }
        val tokens = object : AccessTokenProvider { override suspend fun accessToken() = "id-token" }
        val real = DefaultUserProfileRepository(null, ProfileLocalDataSource(InMemorySecureStore()), tokens, session)
        return DefaultMyBranchRepository(real, session, settings) to real
    }

    @Test
    fun makingASecondaryThePrincipalKeepsTheOldOneAsSecondary() = runTest {
        val (repo, real) = realRepo()
        real.load(user.value!!)
        val sur = BranchRef("suc-2", "Sur", "org-4")
        repo.addOther(centro)
        repo.addOther(norte)
        repo.addOther(sur)

        repo.makePrincipal(norte.id)

        assertEquals(norte, repo.current())
        assertEquals(listOf(sur, centro), repo.otherBranchesNow())
    }

    @Test
    fun withThreeSecondariesTheSwapStillFitsInTheList() = runTest {
        val (repo, real) = realRepo()
        real.load(user.value!!)
        repo.addOther(centro)
        val others = (1..3).map { BranchRef("suc-x$it", "Sucursal $it", "org-1") }
        others.forEach { repo.addOther(it) }

        assertIs<Outcome.Success<Unit>>(repo.makePrincipal(others[1].id))

        assertEquals(others[1], repo.current())
        assertEquals(listOf(others[0], others[2], centro), repo.otherBranchesNow())
    }

    @Test
    fun aNewAccountDoesNotInheritTheBranchChosenByAnotherAccountOnThisPhone() = runTest {
        val settings = MapSettings()
        val (repo, real) = realRepo(settings)
        real.load(user.value!!)
        repo.select(centro)
        assertEquals(centro, repo.current())

        // Another, brand-new account signs in on the same phone: without a branch, "What is your branch?" is not skipped.
        val beto = User("beto", "Beto", "beto@keel.dev")
        user.value = beto
        real.load(beto)
        assertNull(repo.current())
        assertNull(repo.selected.first())
    }
}
