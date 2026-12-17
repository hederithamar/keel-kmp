package dev.keel.foundation.data

import com.russhwolf.settings.MapSettings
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
        val settings = SettingsThemeSettings(phone)

        assertEquals(ThemePreference.System, settings.preference.value)
        assertNull(settings.preference.value.dark)
    }

    @Test
    fun theChoiceIsRememberedWhenTheAppOpensAgain() {
        SettingsThemeSettings(phone).set(ThemePreference.Dark)

        val reopened = SettingsThemeSettings(phone)
        assertEquals(ThemePreference.Dark, reopened.preference.value)
        assertEquals(true, reopened.preference.value.dark)
    }

    @Test
    fun goingBackToThePhoneForgetsTheChoice() {
        val settings = SettingsThemeSettings(phone)
        settings.set(ThemePreference.Light)
        settings.set(ThemePreference.System)

        assertEquals(ThemePreference.System, SettingsThemeSettings(phone).preference.value)
        assertEquals(0, phone.size)
    }

    @Test
    fun aSavedNameThisVersionDoesNotKnowFallsBackToThePhone() {
        phone.putString("theme.preference", "Sepia")

        assertEquals(ThemePreference.System, SettingsThemeSettings(phone).preference.value)
    }
}
