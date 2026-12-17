package dev.keel.foundation.domain

/**
 * Token for calling private APIs on the user's behalf (`Authorization: Bearer ...` header).
 * It renews it if it is about to expire; if the session can no longer be renewed, it closes it and returns null.
 */
interface AccessTokenProvider {
    suspend fun accessToken(): String?
}
