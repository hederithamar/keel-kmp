package dev.keel.core.testing

import dev.keel.core.common.Outcome
import dev.keel.core.domain.AccessTokenProvider
import dev.keel.core.domain.SessionRepository
import dev.keel.core.domain.UserProfileRepository
import dev.keel.core.model.BranchRef
import dev.keel.core.model.User
import dev.keel.core.model.UserProfile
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
