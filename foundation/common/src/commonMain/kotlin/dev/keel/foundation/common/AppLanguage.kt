package dev.keel.foundation.common

import kotlin.concurrent.Volatile

/**
 * Which language the app speaks: the phone's, unless another is set with [chosen] (a person's setting, or a
 * test). The texts ([Texts]) ask for it every time, so a change shows up in whatever is drawn next.
 */
object AppLanguage {
    /** A fixed language ("es", "en-US"); `null` to follow the phone. */
    @Volatile
    var chosen: String? = null

    /** The current language, as the system gives it ("es-MX", "en"). */
    val tag: String get() = chosen ?: systemLanguageTag()

    /** Only the language, without region: "es". */
    val code: String get() = tag.substringBefore('-').substringBefore('_').lowercase()

    /** The position of the current language in [languages]; if the app does not have it, 0 (the fallback). */
    fun index(languages: List<String>): Int = languages.indexOf(code).coerceAtLeast(0)
}

/** The language the person has on their phone or computer, as a tag ("es-MX"). */
internal expect fun systemLanguageTag(): String
