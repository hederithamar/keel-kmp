package dev.keel.foundation.data.repository

import com.russhwolf.settings.Settings
import dev.keel.foundation.common.AppLanguage
import dev.keel.foundation.common.Texts
import dev.keel.foundation.domain.LanguageSettings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Stores on the phone the language the person chose for the app and applies it ([AppLanguage]) on creation and on every
 * change. A stored language the app no longer ships (removed in a new version) is forgotten: it goes back to following the phone.
 */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class SettingsLanguageSettings(private val settings: Settings) : LanguageSettings {
    private val _chosen = MutableStateFlow(settings.getStringOrNull(KEY)?.takeIf { it in Texts.languages })
    override val chosen: StateFlow<String?> = _chosen.asStateFlow()

    init {
        AppLanguage.chosen = _chosen.value
    }

    override fun set(language: String?) {
        val valid = language?.takeIf { it in Texts.languages }
        if (valid == null) settings.remove(KEY) else settings.putString(KEY, valid)
        AppLanguage.chosen = valid
        _chosen.value = valid
    }

    private companion object {
        const val KEY = "language.chosen"
    }
}
