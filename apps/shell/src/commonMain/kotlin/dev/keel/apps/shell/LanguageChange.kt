package dev.keel.apps.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey

/**
 * Repaints [content] from scratch when the [language] changes: the texts are plain strings and do not announce a change.
 * The ViewModels are made again too, because their state already carries texts in the language before. What stays is
 * where the person was: the open screens are kept apart, in [OpenScreens].
 */
@Composable
internal fun RepaintOnLanguageChange(
    language: String?,
    stores: LanguageStores = viewModel { LanguageStores() },
    content: @Composable () -> Unit,
) {
    key(language) {
        val owner = remember {
            object : ViewModelStoreOwner {
                override val viewModelStore = stores.of(language)
            }
        }
        // Once the new language is on screen, the ViewModels of the one before are no longer needed.
        DisposableEffect(Unit) {
            stores.keepOnly(language)
            onDispose { }
        }
        CompositionLocalProvider(LocalViewModelStoreOwner provides owner, content = content)
    }
}

/** The ViewModels of each language. It lives in a ViewModel so that rotating the phone does not lose them. */
internal class LanguageStores : ViewModel() {
    private val stores = mutableMapOf<String?, ViewModelStore>()

    fun of(language: String?): ViewModelStore = stores.getOrPut(language) { ViewModelStore() }

    fun keepOnly(language: String?) {
        (stores.keys - language).forEach { stores.remove(it)?.clear() }
    }

    override fun onCleared() {
        stores.values.forEach { it.clear() }
        stores.clear()
    }
}

/** The screens that are open, remembered outside of what is repainted ([RepaintOnLanguageChange]). */
internal class OpenScreens(private val start: NavKey) {
    private var stack: List<NavKey>? = null

    /** Where to start: the screens that were open or, the first time, [start]. */
    fun initial(): List<NavKey> = stack?.toList()?.ifEmpty { null } ?: listOf(start)

    /** [live] is the stack on screen: it is read when it has to be rebuilt, not copied on every change. */
    fun follow(live: List<NavKey>) {
        stack = live
    }
}
