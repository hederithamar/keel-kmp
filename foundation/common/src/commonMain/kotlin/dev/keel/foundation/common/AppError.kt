package dev.keel.foundation.common

/** Business errors shared across the whole app. The UI decides how to show them. */
sealed interface AppError {
    data object Network : AppError
    data object InvalidCredentials : AppError
    data object EmailAlreadyInUse : AppError

    /** The email already has an account with another method (e.g. password) and it could not be linked automatically: sign in with that method. */
    data object AccountExistsWithDifferentMethod : AppError
    /**
     * Firebase requires a recent sign-in for something sensitive (deleting the account): it must be confirmed that it is the same
     * person. [provider] is what they signed in with ("password" or "google.com"; null if unknown).
     */
    data class RecentLoginRequired(val provider: String?) : AppError

    /** It was confirmed with another account (another email or Google account) instead of the session's. */
    data object WrongAccount : AppError
    data class Unknown(val cause: Throwable? = null) : AppError
}
