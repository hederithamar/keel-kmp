package dev.keel.extras.branches

import dev.keel.foundation.common.Outcome
import dev.keel.foundation.domain.MyBranchRepository
import dev.keel.foundation.model.Branch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class BranchStepState(
    val loading: Boolean = true,
    /** What there is to choose from; null while it loads or if it could not be read. */
    val directory: Directory? = null,
    /** The one they already have. */
    val current: String? = null,
    val query: String = "",
    val organization: String? = null,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
) {
    private val matches: List<Branch> get() = directory?.search(query, organization).orEmpty()

    val results: List<Branch> get() = matches.take(SHOWN)

    /** There are more than the ones shown: they are reached by searching. */
    val more: Boolean get() = matches.size > SHOWN

    companion object {
        const val SHOWN = 20
    }
}

/** What the "Your branch" step does: load the directory, search it and save the one picked. */
internal class BranchChooser(
    private val branches: Branches,
    private val myBranch: MyBranchRepository,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(BranchStepState(current = myBranch.current()?.id))
    val state: StateFlow<BranchStepState> = _state.asStateFlow()

    /** Reads the directory; it is also "Try again". */
    fun load() {
        _state.update { it.copy(loading = true) }
        scope.launch {
            val found = branches.load()
            _state.update { it.copy(loading = false, directory = found) }
        }
    }

    fun search(query: String) = _state.update { it.copy(query = query) }

    fun filter(organization: String?) = _state.update { it.copy(organization = organization) }

    /** Saves [id] as the person's branch and, only once it is saved, [onDone]. One at a time. */
    fun pick(id: String, onDone: () -> Unit) {
        val branch = state.value.directory?.branches?.firstOrNull { it.id == id } ?: return
        if (state.value.saving) return
        _state.update { it.copy(saving = true, saveFailed = false) }
        scope.launch {
            val saved = myBranch.select(branch.ref) is Outcome.Success
            _state.update { it.copy(saving = false, saveFailed = !saved, current = if (saved) id else it.current) }
            if (saved) onDone()
        }
    }
}
