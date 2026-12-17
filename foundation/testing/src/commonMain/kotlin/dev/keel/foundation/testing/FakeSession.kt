package dev.keel.foundation.testing

import dev.keel.foundation.common.Outcome
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.UserProfileRepository
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.model.User
import dev.keel.foundation.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow

/** A session with a fixed person ([user] null = no session); it also serves as whoever provides the token. */
class FakeSession(user: User? = User("ana", "Ana López", "ana@keel.test")) : SessionRepository, AccessTokenProvider {
    override val currentUser = MutableStateFlow(user)

    /** The session token; null without a person. */
    override suspend fun accessToken(): String? = currentUser.value?.let { "token-${it.id}" }
}

/** An in-memory profile: what is saved to it ends up in [profile] and nothing leaves the machine. */
class FakeProfiles(profile: UserProfile? = null) : UserProfileRepository {
    override val profile = MutableStateFlow(profile)

    override fun current(): UserProfile? = profile.value

    override suspend fun load(user: User): Outcome<UserProfile> =
        profile.value?.let { Outcome.Success(it) } ?: error("FakeProfiles: give it a profile before loading it")

    override suspend fun setBranch(branch: BranchRef?): Outcome<Unit> = Outcome.Success(Unit)
}
