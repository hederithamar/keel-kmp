package dev.keel.foundation.domain

import dev.keel.foundation.model.BranchRef
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Picking another branch with the directory search, for whoever acts on branches that are not their own: whoever
 * has that permission everywhere (the admin) or in their organizations (the owner), according to [reach]. Each feature puts it
 * on its screen (`KeelBranchPicker` draws it).
 */
data class BranchPick(
    /** Organizations it searches among: all for the admin, their own for the owner. Empty: cannot pick. */
    val organizations: List<String> = emptyList(),
    /** The organization filter; null = "All". */
    val organization: String? = null,
    val query: String = "",
    val results: List<BranchRef> = emptyList(),
) {
    val enabled: Boolean get() = organizations.isNotEmpty()
}

/** The organizations [reach] covers: all, or their own. */
suspend fun BranchDirectory.organizationsOf(reach: Reach): List<String> = if (reach.everywhere) organizations() else reach.organizations

/** Where whoever has that reach can search ([Roles.reach] of a permission); if there is a single organization, it is already chosen. */
suspend fun BranchDirectory.pickFor(reach: Reach): BranchPick {
    val organizations = organizationsOf(reach)
    return BranchPick(organizations = organizations, organization = organizations.singleOrNull())
}

/**
 * The branches matching what was typed; only from [pick]'s organizations and, with a filter, the chosen one. With nothing
 * typed, all.
 */
suspend fun BranchDirectory.results(pick: BranchPick, limit: Int = 20): List<BranchRef> {
    if (!pick.enabled) return emptyList()
    val found = search(pick.query.trim(), pick.organization, limit = Int.MAX_VALUE)
    return found.filter { it.organization in pick.organizations }.take(limit)
}

/**
 * The search for another branch inside a ViewModel: change the organization or the text and it fetches the results. The
 * [BranchPick] still lives in each screen's state; only what would be repeated on each one is here (search when
 * something changes and do not draw the response of a search that is no longer the current one).
 *
 * ```
 * private val picker = BranchPickSearch(directory, viewModelScope, read = { _state.value.pick }) { change ->
 *     _state.update { it.copy(pick = change(it.pick)) }
 * }
 * fun onPickOrganization(id: String?) = picker.organization(id)
 * ```
 *
 * @param active whether the search is open; closed, it does not search.
 */
class BranchPickSearch(
    private val directory: BranchDirectory,
    private val scope: CoroutineScope,
    private val read: () -> BranchPick,
    private val active: () -> Boolean = { true },
    private val write: ((BranchPick) -> BranchPick) -> Unit,
) {
    /** Filters by organization (null = "All") and searches. */
    fun organization(organization: String?) {
        write { it.copy(organization = organization) }
        search()
    }

    /** Changes the text and searches. */
    fun query(query: String) {
        write { it.copy(query = query) }
        search()
    }

    /** Leaves the search blank (on opening it, closing it or after picking) and searches again if it is still open. */
    fun clear() {
        write { it.copy(query = "", results = emptyList()) }
        search()
    }

    /** Searches with what there is now; if the organization or the text changed while it arrives, the response is discarded. */
    fun search() {
        if (!active()) return
        val asked = read()
        scope.launch {
            val results = directory.results(asked)
            write { if (it.query == asked.query && it.organization == asked.organization) it.copy(results = results) else it }
        }
    }
}
