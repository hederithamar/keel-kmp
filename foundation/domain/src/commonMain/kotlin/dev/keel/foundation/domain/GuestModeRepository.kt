package dev.keel.foundation.domain

/**
 * Guest mode: the app is used without an account (hub, content, verticals). An account is only needed for what is
 * personal (picking a branch, profile, saved items).
 *
 * [explored] remembers that the person already chose "Explore without an account" once: since then the app opens
 * straight into the hub, without showing sign-in again.
 */
interface GuestModeRepository {
    val explored: Boolean
    fun markExplored()
}
