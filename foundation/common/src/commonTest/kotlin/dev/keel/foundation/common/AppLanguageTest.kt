package dev.keel.foundation.common

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** The app speaks the person's language, and the fallback when it does not have it. */
class AppLanguageTest {
    @AfterTest fun backToSystemLanguage() { AppLanguage.chosen = null }

    @Test
    fun theTextsFollowTheLanguage() {
        AppLanguage.chosen = "es"
        val spanish = Texts.Common.back
        AppLanguage.chosen = "en"
        assertNotEquals(spanish, Texts.Common.back, "the same text, read again, comes out in the new language")
        assertEquals("Back", Texts.Common.back)
    }

    @Test
    fun theRegionDoesNotMatter() {
        AppLanguage.chosen = "es-MX"
        assertEquals("es", AppLanguage.code)
        assertEquals("Volver", Texts.Common.back)
        AppLanguage.chosen = "es_419"
        assertEquals("Volver", Texts.Common.back)
    }

    @Test
    fun aLanguageTheAppDoesNotHaveFallsBackToEnglish() {
        AppLanguage.chosen = "ja-JP"
        assertEquals(0, AppLanguage.index(Texts.languages))
        assertEquals("Back", Texts.Common.back)
    }

    @Test
    fun theGapsAreFilledInEveryLanguage() {
        AppLanguage.chosen = "en"
        assertEquals("The code has 8 letters and numbers.", Texts.Codes.length(8))
        AppLanguage.chosen = "es"
        assertEquals("El código tiene 8 letras y números.", Texts.Codes.length(8))
    }

    @Test
    fun withoutAChoiceItFollowsThePhone() {
        AppLanguage.chosen = null
        assertEquals(systemLanguageTag(), AppLanguage.tag)
    }
}
