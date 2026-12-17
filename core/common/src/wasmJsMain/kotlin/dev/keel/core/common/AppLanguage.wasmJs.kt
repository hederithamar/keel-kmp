package dev.keel.core.common

private fun browserLanguage(): String = js("navigator.language || ''")

internal actual fun systemLanguageTag(): String = browserLanguage()
