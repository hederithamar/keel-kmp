package dev.keel.foundation.dashboard

import dev.keel.foundation.domain.MyBranchRepository
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.UserProfileRepository

/**
 * What a layout can say about the person (`{{user.firstName}}`, `{{user.branch.name|Choose your branch}}`…) and what they
 * have, for `"requires"`. The screens and the navigation outside the hub ([AppNavViewModel]) read the same layout, so they
 * resolve it the same way. It does not leave the phone.
 */
internal class LayoutVariables(
    private val session: SessionRepository,
    private val profiles: UserProfileRepository,
    private val myBranch: MyBranchRepository,
    private val sources: Set<ScreenVariables>,
) {
    /** Their name: the profile's or, while it has not loaded, the sign-in's. */
    fun userName(): String =
        profiles.current()?.name?.takeIf { it.isNotBlank() } ?: session.currentUser.value?.name.orEmpty()

    fun has(): Set<String> = if (myBranch.viewingNow() != null) setOf(ScreenLayoutParser.BRANCH) else emptySet()

    fun current(): Map<String, String> = buildMap {
        val profile = profiles.current()
        val name = userName()
        put("user.name", name)
        put("user.firstName", name.substringBefore(" "))
        // Profile: the hero's initial and the email (resolved on the phone; they go nowhere).
        put("user.initial", name.trim().take(1).uppercase())
        put("user.email", session.currentUser.value?.email.orEmpty())
        profile?.address?.let { address ->
            put("user.address.label", address.label)
            put("user.address.line", address.line)
        }
        profile?.let { put("user.tier", it.tier) }
        // Their branch: the one being viewed (one of theirs). With none, the layout uses its default text
        // (`{{user.branch.name|Elige tu sucursal}}`).
        myBranch.viewingNow()?.let { branch ->
            put("user.branch.name", branch.name)
            branch.organization?.let { put("user.branch.organization", it) }
        }
        sources.forEach { putAll(it.current()) }
    }
}
