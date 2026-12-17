package dev.keel.foundation.domain

import kotlinx.coroutines.flow.StateFlow

/**
 * The **active place**: someone who has roles in several organizations, branches or groups picks which one they are in, and the app
 * remembers it on the device. A feature that shows "my place's" content asks here which one it is ([of]) and observes
 * [chosen] to find out when it changes.
 */
interface ActiveRole {
    /** The key ([RoleHolding.key]) of the chosen role; `null` if the person has not chosen. */
    val chosen: StateFlow<String?>

    fun choose(holding: RoleHolding)

    /** Of [roles], which one they are in: the chosen one if they still hold it; otherwise the first. `null` with no roles. */
    fun of(roles: Roles): RoleHolding? = roles.held.firstOrNull { it.key == chosen.value } ?: roles.held.firstOrNull()
}

/** What tells one role of the same person from another: which one it is and in which place. */
val RoleHolding.key: String get() = "$kind@${group ?: branch?.id ?: organization.orEmpty()}"

/** With nowhere to store: it lasts while the app is open. For tests and previews. */
class MemoryActiveRole(initial: String? = null) : ActiveRole {
    private val state = kotlinx.coroutines.flow.MutableStateFlow(initial)
    override val chosen: StateFlow<String?> = state

    override fun choose(holding: RoleHolding) {
        state.value = holding.key
    }
}
