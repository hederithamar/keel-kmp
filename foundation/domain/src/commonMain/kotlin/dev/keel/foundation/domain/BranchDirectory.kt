package dev.keel.foundation.domain

import dev.keel.foundation.model.BranchRef

/**
 * The branch directory for features (implemented by whoever runs the project's branches): the
 * organizations and the search. It is used, e.g., when publishing a notice to pick another branch.
 */
interface BranchDirectory {
    /** The organization ids, in order. */
    suspend fun organizations(): List<String>

    /** The active branches of [organization] (null = all) matching [query] (empty = all), up to [limit]. */
    suspend fun search(query: String, organization: String?, limit: Int = 20): List<BranchRef>
}
