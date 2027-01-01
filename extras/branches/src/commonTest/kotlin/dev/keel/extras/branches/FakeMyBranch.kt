package dev.keel.extras.branches

import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Outcome
import dev.keel.foundation.domain.MyBranchRepository
import dev.keel.foundation.model.BranchRef
import kotlinx.coroutines.flow.MutableStateFlow

/** The person's branch in memory; with [fails], it is not saved. */
internal class FakeMyBranch(branch: BranchRef? = null) : MyBranchRepository {
    override val selected = MutableStateFlow(branch)
    var fails = false

    override fun current(): BranchRef? = selected.value

    override suspend fun select(branch: BranchRef?): Outcome<Unit> {
        if (fails) return Outcome.Failure(AppError.Network)
        selected.value = branch
        return Outcome.Success(Unit)
    }
}

/** A directory that answers what the test says; null = it could not be read. */
internal class FakeBranches(var directory: Directory?) : Branches {
    override suspend fun load(): Directory? = directory
    override fun known(): Directory? = directory
}
