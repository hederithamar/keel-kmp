package dev.keel.foundation.common

/**
 * Profile › Appearance: whether the app is light, dark or follows the phone. Until the person chooses it is [Default]
 * (identity.properties › `app.theme`; like the phone if not said). It is saved by name: do not change the option names.
 */
enum class ThemePreference {
    System,
    Light,
    Dark,
    ;

    companion object {
        /** What the app looks like until the person chooses: the project's `app.theme`. */
        val Default: ThemePreference = when (AppIdentity.THEME) {
            "light" -> Light
            "dark" -> Dark
            else -> System
        }
    }

    /** `true` dark, `false` light, `null` whatever the phone says. */
    val dark: Boolean?
        get() = when (this) {
            System -> null
            Light -> false
            Dark -> true
        }
}
