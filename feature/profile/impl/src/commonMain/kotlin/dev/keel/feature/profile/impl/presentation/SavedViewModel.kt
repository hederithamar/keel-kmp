package dev.keel.feature.profile.impl.presentation

import androidx.compose.foundation.lazy.items
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.keel.foundation.domain.SavedRepository
import dev.keel.foundation.model.SavedItem
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class SavedViewModel(private val saved: SavedRepository) : ViewModel() {
    val items: StateFlow<List<SavedItem>> = saved.items

    fun remove(item: SavedItem) {
        viewModelScope.launch { saved.remove(item.id) }
    }
}
