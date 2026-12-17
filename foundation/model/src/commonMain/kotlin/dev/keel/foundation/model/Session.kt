package dev.keel.foundation.model

import kotlinx.serialization.Serializable

/**
 * Session stored on the device.
 * @property refreshToken to renew [token]; null if the backend does not use it.
 * @property expiresAtEpochMillis when [token] expires; null if it does not expire.
 */
@Serializable
data class Session(
    val user: User,
    val token: String,
    val refreshToken: String? = null,
    val expiresAtEpochMillis: Long? = null,
)
