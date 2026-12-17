package dev.keel.foundation.common

/**
 * Profile › Appearance: whether the app is light, dark or follows the phone ([System], the default). It is saved by name:
 * do not change the option names.
 */
enum class ThemePreference {
    System,
    Light,
    Dark,
    ;

    /** `true` dark, `false` light, `null` whatever the phone says. */
    val dark: Boolean?
        get() = when (this) {
            System -> null
            Light -> false
            Dark -> true
        }
}
