package dev.keel.foundation.testing

import dev.keel.foundation.domain.FeatureFlag
import dev.keel.foundation.domain.FeatureFlags
import dev.keel.foundation.domain.Roles
import dev.keel.foundation.domain.RolesRepository
import kotlinx.coroutines.flow.MutableStateFlow

/** The roles of whoever holds the session, set by hand: change [roles] and the next read sees it. */
class FakeRoles(var roles: Roles = Roles()) : RolesRepository {
    /** How many times it was asked to read them again from the server. */
    var refreshed = 0
        private set

    override suspend fun roles(): Roles = roles

    override suspend fun refresh(): Roles {
        refreshed++
        return roles
    }
}

/** In-memory feature flags: each one holds its store value until the test changes it with [override]. */
class FakeFeatureFlags(override val all: List<FeatureFlag> = emptyList()) : FeatureFlags {
    override val overrides = MutableStateFlow(emptyMap<String, Boolean>())

    /** What the server would say: the test fills it in to see what happens when it turns something on or off. */
    override val remote = MutableStateFlow(emptyMap<String, Boolean>())

    override fun isOn(flag: FeatureFlag): Boolean = overrides.value[flag.id] ?: remote.value[flag.id] ?: flag.default

    override fun override(flag: FeatureFlag, on: Boolean?) {
        overrides.value = if (on == null) overrides.value - flag.id else overrides.value + (flag.id to on)
    }
}
