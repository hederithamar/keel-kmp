package dev.keel.foundation.data.startup

import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.domain.UserProfileRepository
import dev.keel.foundation.startup.InitContext
import dev.keel.foundation.startup.InitPhase
import dev.keel.foundation.startup.Initializer
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding

/**
 * Loads (or creates, the first time) the user's profile before showing home, so SDUI already has
 * their name and address. It runs on sign-in and when opening the app with a session. Optional: without a network
 * home appears with the latest copy or with what sign-in provided.
 */
@Inject
@ContributesIntoSet(AppScope::class, binding = binding<Initializer>())
class UserProfileInitializer(private val profiles: UserProfileRepository) : Initializer {
    override val id = "user-profile"
    override val label: String get() = Texts.Common.yourProfile
    override val phase = InitPhase.PostAuth

    override suspend fun initialize(context: InitContext) {
        val user = context.user ?: return
        // Failure visible in the startup report (the app carries on: it is not critical and there is already a fallback profile).
        val result = profiles.load(user)
        if (result is Outcome.Failure) throw IllegalStateException("Could not load the profile: ${result.error}")
    }
}
