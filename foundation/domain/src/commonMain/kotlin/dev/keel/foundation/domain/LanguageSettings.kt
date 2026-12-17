package dev.keel.foundation.domain

import kotlinx.coroutines.flow.StateFlow

/**
 * Profile › Your experience › Language: the language the person chose for the app, saved on the phone; `null` means
 * follow the phone. Whoever saves it also sets it in `AppLanguage`, which is where the texts read from.
 */
interface LanguageSettings {
    val chosen: StateFlow<String?>
    fun set(language: String?)
}
