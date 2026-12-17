package dev.keel.foundation.common

private fun browserLanguage(): String = js("navigator.language || ''")

internal actual fun systemLanguageTag(): String = browserLanguage()
