package dev.keel.feature.profile.impl.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.keel.foundation.domain.SavedRepository
import dev.keel.foundation.domain.SectionLocks
import dev.keel.foundation.model.SavedItem
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class SavedViewModel(private val saved: SavedRepository, private val sectionLocks: SectionLocks = SectionLocks()) : ViewModel() {
    /** What they saved, without what is hidden now: it stays saved and comes back when its section does. */
    val items: StateFlow<List<SavedItem>> = combine(saved.items, sectionLocks.locks) { items, _ -> shown(items) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), shown(saved.items.value))

    private fun shown(items: List<SavedItem>) = items.filterNot { sectionLocks.isHidden(it.action) }

    fun remove(item: SavedItem) {
        viewModelScope.launch { saved.remove(item.id) }
    }

    private companion object {
        const val STOP_MS = 5_000L
    }
}
