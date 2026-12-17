package dev.keel.foundation.common

import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages

// iOS restarts the app when the language changes: it is read once.
private val tag: String by lazy { (NSLocale.preferredLanguages.firstOrNull() as? String) ?: "en" }

internal actual fun systemLanguageTag(): String = tag
