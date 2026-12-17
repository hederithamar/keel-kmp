package dev.keel.foundation.data

import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.data.local.InMemorySecureStore
import dev.keel.foundation.data.local.SessionLocalDataSource
import dev.keel.foundation.data.remote.FakeAuthRemoteDataSource
import dev.keel.foundation.data.repository.DefaultAuthRepository
import dev.keel.foundation.model.AppleCredential
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class DefaultAuthRepositoryTest {

    private val settings = MapSettings()
    private val secure = InMemorySecureStore()
    private fun repository() = DefaultAuthRepository(FakeAuthRemoteDataSource(), SessionLocalDataSource(secure, settings))

    @Test
    fun loginPublishesUserAndPersistsSession() = runTest {
        val repo = repository()
        assertIs<Outcome.Success<*>>(repo.login("demo@keel.dev", "123456"))
        assertEquals("Demo", repo.currentUser.value?.name)

        // A new instance (app restarted) recovers the stored session.
        assertEquals("demo@keel.dev", repository().currentUser.value?.email)
    }

    @Test
    fun wrongPasswordReturnsInvalidCredentials() = runTest {
        val result = repository().login("demo@keel.dev", "wrong")
        assertEquals(Outcome.Failure(AppError.InvalidCredentials), result)
    }

    @Test
    fun registerThenLogoutClearsSession() = runTest {
        val repo = repository()
        assertIs<Outcome.Success<*>>(repo.register("Ana", "ana@keel.dev", "123456"))
        assertEquals("Ana", repo.currentUser.value?.name)

        repo.logout()
        assertNull(repo.currentUser.value)
        assertNull(repository().currentUser.value)
    }

    @Test
    fun registeringExistingEmailFails() = runTest {
        val result = repository().register("Other", "demo@keel.dev", "123456")
        assertEquals(Outcome.Failure(AppError.EmailAlreadyInUse), result)
    }

    @Test
    fun sessionSavedByOlderVersionsIsMovedToTheSecureStore() {
        settings.putString("session", """{"user":{"id":"1","name":"Demo","email":"demo@keel.dev"},"token":"t"}""")

        assertEquals("Demo", repository().currentUser.value?.name)
        assertNull(settings.getStringOrNull("session"))
        assertEquals(true, secure.read("session")?.contains("demo@keel.dev"))
    }

    @Test
    fun reauthenticateKeepsTheSameUserAndChecksThePassword() = runTest {
        val repo = repository()
        repo.login("demo@keel.dev", "123456")
        assertEquals(Outcome.Failure(AppError.InvalidCredentials), repo.reauthenticate("wrong"))
        assertEquals(Outcome.Success(Unit), repo.reauthenticate("123456"))
        assertEquals("demo@keel.dev", repo.currentUser.value?.email)
    }

    @Test
    fun reauthenticatingWithAnotherAccountLeavesTheSessionAsItWas() = runTest {
        val remote = FakeAuthRemoteDataSource()
        val repo = DefaultAuthRepository(remote, SessionLocalDataSource(secure, settings))
        repo.register("Ana", "ana@keel.dev", "123456")
        val token = secure.read("session")
        // Google returns another person (the demo one): the session is not changed.
        val other = DefaultAuthRepository(object : dev.keel.foundation.data.remote.AuthRemoteDataSource by remote {
            override suspend fun signInWithGoogle(idToken: String) = remote.login(dev.keel.foundation.data.remote.LoginRequest("demo@keel.dev", "123456"))
        }, SessionLocalDataSource(secure, settings))
        assertEquals(Outcome.Failure(AppError.WrongAccount), other.reauthenticateWithGoogle("google"))
        assertEquals(token, secure.read("session"))
        assertEquals("ana@keel.dev", other.currentUser.value?.email)
    }

    @Test
    fun confirmingWithAppleOnIphoneRevokesTheAccessBeforeDeleting() = runTest {
        val remote = FakeAuthRemoteDataSource()
        val revoked = mutableListOf<String>()
        val apple = object : dev.keel.foundation.data.remote.AuthRemoteDataSource by remote {
            override suspend fun signInWithApple(idToken: String, rawNonce: String, name: String?) =
                remote.login(dev.keel.foundation.data.remote.LoginRequest("demo@keel.dev", "123456"))

            override suspend fun revokeApple(authorizationCode: String, idToken: String) {
                revoked += authorizationCode
            }
        }
        val repo = DefaultAuthRepository(apple, SessionLocalDataSource(secure, settings))
        assertIs<Outcome.Success<*>>(repo.signInWithApple(AppleCredential.AppleToken("jwt", "nonce", "code-1", null)))

        assertEquals(Outcome.Success(Unit), repo.reauthenticateWithApple(AppleCredential.AppleToken("jwt", "nonce", "code-2", null)))
        assertEquals(listOf("code-2"), revoked)
    }

    @Test
    fun theSessionFromTheSiteDoesNotRevokeAgain() = runTest {
        val remote = FakeAuthRemoteDataSource()
        var revokes = 0
        val apple = object : dev.keel.foundation.data.remote.AuthRemoteDataSource by remote {
            override suspend fun sessionFromTokens(idToken: String, refreshToken: String, expiresInSeconds: Long?, name: String?) =
                remote.login(dev.keel.foundation.data.remote.LoginRequest("demo@keel.dev", "123456"))

            override suspend fun revokeApple(authorizationCode: String, idToken: String) {
                revokes++
            }
        }
        val repo = DefaultAuthRepository(apple, SessionLocalDataSource(secure, settings))
        val session = AppleCredential.FirebaseSession("id", "rt", 3600, null)
        assertIs<Outcome.Success<*>>(repo.signInWithApple(session))
        assertEquals(Outcome.Success(Unit), repo.reauthenticateWithApple(session))
        assertEquals(0, revokes)
    }
}
