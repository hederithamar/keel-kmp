package dev.keel.extras.branches

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import dev.keel.foundation.model.Branch
import dev.keel.foundation.model.Organization
import dev.keel.foundation.navigation.ScreenDesign

/**
 * How "Your branch" is drawn, when a project does not want the base's page (a [ScreenDesign]), inside the onboarding frame. Reading the
 * directory, searching it, saving the one picked and when the step is offered stay here.
 */
fun interface BranchDesign : ScreenDesign {
    override val screen get() = BranchDesign::class

    @Composable
    fun Content(state: BranchState, actions: BranchActions)
}

/** What there is to show. */
@Immutable
data class BranchState(
    val loading: Boolean = true,
    /** The directory could not be read: [BranchActions.onRetry]. It is not the same as [empty]. */
    val offline: Boolean = false,
    /** There are no branches to choose from, whatever is searched. */
    val empty: Boolean = false,
    /** The branch they already have; null if none. */
    val current: Branch? = null,
    val query: String = "",
    /** The organizations that have branches, to filter by one. */
    val organizations: List<Organization> = emptyList(),
    /** The id of the one it is filtered by; null = all. */
    val organization: String? = null,
    /** What was found, by name; only the first ones if there are [more]. */
    val results: List<Branch> = emptyList(),
    /** There are more than [results]: they are reached by searching. */
    val more: Boolean = false,
    /** The one picked is being saved. */
    val saving: Boolean = false,
    /** It could not be saved: they can pick again. */
    val saveFailed: Boolean = false,
) {
    /** What an organization is called; its id if it is not known. */
    fun organizationName(id: String): String = organizations.firstOrNull { it.id == id }?.name ?: id
}

/** What the person can do. Skipping the step belongs to the frame (`StepControls`). */
@Immutable
class BranchActions(
    val onRetry: () -> Unit,
    val onQuery: (String) -> Unit,
    /** Filters by an organization's id; null = all. */
    val onOrganization: (String?) -> Unit,
    /** Saves it and, once saved, leaves the step. */
    val onPick: (Branch) -> Unit,
)
