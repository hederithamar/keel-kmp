package dev.keel.foundation.data.local

import dev.keel.foundation.common.attempt
import dev.keel.foundation.model.UserProfile
import kotlinx.serialization.json.Json

/** Last copy of the profile, encrypted (it holds the address), to start without a network. Deleted on sign-out. */
internal class ProfileLocalDataSource(private val secure: SecureStore) {

    private val json = Json { ignoreUnknownKeys = true }

    fun read(uid: String): UserProfile? = secure.read(KEY)
        ?.let { attempt { json.decodeFromString(UserProfile.serializer(), it) }.getOrNull() }
        ?.takeIf { it.uid == uid }

    fun write(profile: UserProfile) = secure.write(KEY, json.encodeToString(UserProfile.serializer(), profile))

    fun clear() = secure.remove(KEY)

    private companion object {
        const val KEY = "profile"
    }
}
