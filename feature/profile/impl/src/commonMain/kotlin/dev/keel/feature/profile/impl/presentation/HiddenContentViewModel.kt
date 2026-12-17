package dev.keel.feature.profile.impl.presentation

import androidx.lifecycle.ViewModel
import dev.keel.foundation.domain.HiddenContent
import dev.keel.foundation.model.Hidden
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.StateFlow

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class HiddenContentViewModel(private val content: HiddenContent) : ViewModel() {
    val hidden: StateFlow<Hidden> = content.hidden

    fun showAuthor(uid: String) = content.showAuthor(uid)
    fun showItem(path: String) = content.showItem(path)
}
