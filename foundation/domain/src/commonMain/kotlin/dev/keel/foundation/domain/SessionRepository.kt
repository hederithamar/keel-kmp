package dev.keel.foundation.domain

import dev.keel.foundation.model.User
import kotlinx.coroutines.flow.StateFlow

/**
 * Single source for the authenticated user. It is the "shared data" that connects
 * the pieces: sign-in/sign-up write it and home/profile read it, without knowing each other.
 */
interface SessionRepository {
    val currentUser: StateFlow<User?>
}
