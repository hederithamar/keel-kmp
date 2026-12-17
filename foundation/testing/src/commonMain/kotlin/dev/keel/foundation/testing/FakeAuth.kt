package dev.keel.foundation.testing

import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.domain.AuthRepository
import dev.keel.foundation.model.User

/**
 * Sign-in and sign-up, fake: the password [PASSWORD] and the Google token [GOOGLE_TOKEN] get in; anything else
 * fails the way the server would. It records in [calls] what it was asked, in order.
 *
 * To test a specific error, [failWith]: the next thing asked of it fails with that (once).
 */
class FakeAuth : AuthRepository {
    val calls = mutableListOf<String>()

    /** The next thing asked of it fails with this error. */
    var failWith: AppError? = null

    /** `null` = the backend does not know (like an old session); change it to test the unconfirmed email. */
    var emailVerified: Boolean? = true

    private fun <T> answer(call: String, value: () -> Outcome<T>): Outcome<T> {
        calls += call
        return failWith?.let { failWith = null; Outcome.Failure(it) } ?: value()
    }

    override suspend fun login(email: String, password: String): Outcome<User> = answer("login") {
        if (password == PASSWORD) Outcome.Success(User("1", "Demo", email)) else Outcome.Failure(AppError.InvalidCredentials)
    }

    override suspend fun register(name: String, email: String, password: String): Outcome<User> =
        answer("register") { Outcome.Success(User("2", name, email)) }

    override suspend fun signInWithGoogle(idToken: String): Outcome<User> = answer("google") {
        if (idToken == GOOGLE_TOKEN) Outcome.Success(User("g", "Ana Google", "ana@gmail.com"))
        else Outcome.Failure(AppError.AccountExistsWithDifferentMethod)
    }

    override suspend fun logout() {
        calls += "logout"
    }

    override suspend fun reauthenticate(password: String): Outcome<Unit> = answer("reauthenticate") {
        if (password == PASSWORD) Outcome.Success(Unit) else Outcome.Failure(AppError.InvalidCredentials)
    }

    override fun isEmailVerified(): Boolean? = emailVerified

    companion object {
        const val PASSWORD = "123456"
        const val GOOGLE_TOKEN = "google-ok"
    }
}
