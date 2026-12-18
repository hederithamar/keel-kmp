package dev.keel.foundation.data

import com.russhwolf.settings.MapSettings
import dev.keel.foundation.common.AppIdentity
import dev.keel.foundation.common.ThemePreference
import dev.keel.foundation.data.repository.SettingsThemeSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Profile › Appearance: what the person chooses is remembered when the app is reopened. */
class ThemeSettingsTest {
    private val phone = MapSettings()

    @Test
    fun withoutAChoiceTheAppFollowsThePhone() {
        val settings = SettingsThemeSettings(phone, ThemePreference.System)

        assertEquals(ThemePreference.System, settings.preference.value)
        assertNull(settings.preference.value.dark)
    }

    @Test
    fun theChoiceIsRememberedWhenTheAppOpensAgain() {
        SettingsThemeSettings(phone, ThemePreference.System).set(ThemePreference.Dark)

        val reopened = SettingsThemeSettings(phone, ThemePreference.System)
        assertEquals(ThemePreference.Dark, reopened.preference.value)
        assertEquals(true, reopened.preference.value.dark)
    }

    @Test
    fun goingBackToThePhoneForgetsTheChoice() {
        val settings = SettingsThemeSettings(phone, ThemePreference.System)
        settings.set(ThemePreference.Light)
        settings.set(ThemePreference.System)

        assertEquals(ThemePreference.System, SettingsThemeSettings(phone, ThemePreference.System).preference.value)
        assertEquals(0, phone.size)
    }

    @Test
    fun aSavedNameThisVersionDoesNotKnowFallsBackToThePhone() {
        phone.putString("theme.preference", "Sepia")

        assertEquals(ThemePreference.System, SettingsThemeSettings(phone, ThemePreference.System).preference.value)
    }

    @Test
    fun aProjectThatStartsLightSavesNothingUntilThePersonChoosesSomethingElse() {
        val settings = SettingsThemeSettings(phone, ThemePreference.Light)
        assertEquals(ThemePreference.Light, settings.preference.value)

        settings.set(ThemePreference.System)
        assertEquals(ThemePreference.System, SettingsThemeSettings(phone, ThemePreference.Light).preference.value)

        settings.set(ThemePreference.Light)
        assertEquals(0, phone.size)
    }

    @Test
    fun theDefaultComesFromAppTheme() {
        val expected = when (AppIdentity.THEME) {
            "light" -> ThemePreference.Light
            "dark" -> ThemePreference.Dark
            else -> ThemePreference.System
        }
        assertEquals(expected, ThemePreference.Default)
        assertEquals(expected, SettingsThemeSettings(phone).preference.value)
    }
}
