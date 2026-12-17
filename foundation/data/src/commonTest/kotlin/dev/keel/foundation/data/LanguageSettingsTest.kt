package dev.keel.foundation.data

import com.russhwolf.settings.MapSettings
import dev.keel.foundation.common.AppLanguage
import dev.keel.foundation.common.Texts
import dev.keel.foundation.data.repository.SettingsLanguageSettings
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Profile › Language: what the person chooses applies immediately and is remembered when the app is reopened. */
class LanguageSettingsTest {
    private val phone = MapSettings()

    @AfterTest fun backToSystemLanguage() { AppLanguage.chosen = null }

    @Test
    fun withoutAChoiceTheAppFollowsThePhone() {
        val settings = SettingsLanguageSettings(phone)

        assertNull(settings.chosen.value)
        assertNull(AppLanguage.chosen)
    }

    @Test
    fun choosingALanguageChangesTheTextsRightAwayAndIsRemembered() {
        SettingsLanguageSettings(phone).set("es")
        assertEquals("Volver", Texts.Common.back)

        // App opened again: what was stored applies on creation, before anything is drawn.
        AppLanguage.chosen = null
        val reopened = SettingsLanguageSettings(phone)
        assertEquals("es", reopened.chosen.value)
        assertEquals("Volver", Texts.Common.back)

        reopened.set("en")
        assertEquals("Back", Texts.Common.back)
    }

    @Test
    fun goingBackToThePhoneLanguageForgetsTheChoice() {
        val settings = SettingsLanguageSettings(phone)
        settings.set("es")
        settings.set(null)

        assertNull(AppLanguage.chosen)
        assertNull(SettingsLanguageSettings(phone).chosen.value)
    }

    @Test
    fun aLanguageTheAppDoesNotHaveIsNotKept() {
        phone.putString("language.chosen", "xx")
        assertNull(SettingsLanguageSettings(phone).chosen.value, "a stored one that this version no longer ships")

        val settings = SettingsLanguageSettings(phone)
        settings.set("ja")
        assertNull(settings.chosen.value)
        assertNull(AppLanguage.chosen)
    }
}
