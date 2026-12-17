package dev.keel.feature.profile.impl.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.keel.foundation.onboarding.tips.Tips
import dev.keel.foundation.onboarding.tips.WhatsNewGroup
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class WhatsNewViewModel(private val tips: Tips) : ViewModel() {
    private val _groups = MutableStateFlow<List<WhatsNewGroup>?>(null)
    val groups: StateFlow<List<WhatsNewGroup>?> = _groups.asStateFlow()

    fun load() {
        viewModelScope.launch { _groups.value = tips.whatsNewGroups() }
    }

    /** On leaving: what they saw here no longer carries a dot nor shows on home. */
    fun seen() {
        _groups.value?.flatMap { it.features + it.content }?.filter { it.unseen }?.map { it.news.id }?.takeIf { it.isNotEmpty() }?.let(tips::markSeen)
    }
}
