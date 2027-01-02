package dev.keel.foundation.testing

import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.domain.MyBranchRepository
import dev.keel.foundation.model.BranchRef
import kotlinx.coroutines.flow.MutableStateFlow

/** The person's branches in memory; with [fails], choosing one is not saved. */
class FakeMyBranch(branch: BranchRef? = null, others: List<BranchRef> = emptyList()) : MyBranchRepository {
    override val selected = MutableStateFlow(branch)
    override val otherBranches = MutableStateFlow(others)
    var fails = false

    override fun current(): BranchRef? = selected.value

    override fun otherBranchesNow(): List<BranchRef> = otherBranches.value

    override suspend fun select(branch: BranchRef?): Outcome<Unit> {
        if (fails) return Outcome.Failure(AppError.Network)
        selected.value = branch
        return Outcome.Success(Unit)
    }
}
