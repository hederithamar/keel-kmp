package dev.keel.foundation.domain

import kotlinx.coroutines.flow.flowOf
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.model.BranchRef
import kotlinx.coroutines.flow.Flow

/**
 * The person's branches. [selected] is their **main** branch (the one they chose as theirs: their notices, their
 * roles); [otherBranches], the others they also visit (up to 3: they see their hours and receive their notices);
 * [viewing], the one they are viewing now (chosen on the phone; if none chosen, the main one).
 *
 * When signed in, the main one lives only in their profile (server): the phone's does not count, because another
 * account may have chosen it. When signed out, on the phone.
 */
interface MyBranchRepository {
    val selected: Flow<BranchRef?>

    fun current(): BranchRef?

    /** No main branch yet: onboarding does not ask what depends on having one. */
    fun exploring(): Boolean = current() == null

    /** Changes the main one; null removes it. */
    suspend fun select(branch: BranchRef?): Outcome<Unit>

    /** The others they also visit (without the main one). */
    val otherBranches: Flow<List<BranchRef>> get() = flowOf(emptyList())

    fun otherBranchesNow(): List<BranchRef> = emptyList()

    /** The one being viewed: one of theirs; if none chosen (or if it is no longer theirs), the main one. */
    val viewing: Flow<BranchRef?> get() = selected

    fun viewingNow(): BranchRef? = current()

    /** View another of their branches (only on the phone: it does not change the main one). */
    fun view(id: String) = Unit

    /** Adds one they also visit. Without a main one, it becomes the main one. */
    suspend fun addOther(branch: BranchRef): Outcome<Unit> = select(branch)

    /** Removes one of those they also visit. */
    suspend fun removeOther(id: String): Outcome<Unit> = Outcome.Success(Unit)

    /** One of those they also visit becomes the main one; the previous main one stays among those they also visit. */
    suspend fun makePrincipal(id: String): Outcome<Unit> = Outcome.Success(Unit)
}
