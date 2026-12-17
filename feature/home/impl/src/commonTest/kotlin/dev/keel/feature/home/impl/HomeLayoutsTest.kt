package dev.keel.feature.home.impl

import dev.keel.foundation.common.AppLanguage
import dev.keel.foundation.common.Texts
import dev.keel.foundation.dashboard.HubChrome
import dev.keel.foundation.dashboard.ScreenLayoutParser
import dev.keel.foundation.dashboard.SimpleChrome
import dev.keel.feature.home.impl.dashboard.AllDashboard
import dev.keel.feature.home.impl.dashboard.HomeDashboard
import dev.keel.feature.home.impl.dashboard.json
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * The Home flows: what is seen when the server does not answer (the packaged layouts) is read whole, in each
 * language, and "See all" leads to the screen that does exist.
 */
class HomeLayoutsTest {
    @AfterTest
    fun tearDown() {
        AppLanguage.chosen = null
    }

    @Test
    fun thePackagedHomeIsReadWholeInEveryLanguage() {
        for (language in listOf("en", "es")) {
            AppLanguage.chosen = language
            val result = ScreenLayoutParser.parse(HomeDashboard.LAYOUT)
            val layout = assertNotNull(result.layout, "home in $language: ${result.skipped}")
            assertTrue(result.skipped.isEmpty(), "home in $language was skipped: ${result.skipped}")
            // With no name yet, the greeting uses its fallback text: the raw variable is never seen.
            val title = assertIs<HubChrome>(layout.chrome).hero?.title.orEmpty()
            assertTrue(title.isNotBlank() && "{{" !in title, "saludo en $language: «$title»")
            assertEquals(listOf("whats-new", "accesos", "ver-todo"), layout.sections.map { it.id })
        }
    }

    @Test
    fun theHomeGreetsThePersonByName() {
        val layout = ScreenLayoutParser.parse(HomeDashboard.LAYOUT, variables = mapOf("user.firstName" to "Ana")).layout
        assertTrue("Ana" in assertIs<HubChrome>(layout?.chrome).hero?.title.orEmpty())
    }

    @Test
    fun theTextsOfTheHomeChangeWithTheLanguage() {
        AppLanguage.chosen = "en"
        val english = HomeDashboard.LAYOUT
        AppLanguage.chosen = "es"
        assertNotEquals(english, HomeDashboard.LAYOUT)
    }

    @Test
    fun seeAllOpensAScreenThatIsReadWholeToo() {
        for (language in listOf("en", "es")) {
            AppLanguage.chosen = language
            val result = ScreenLayoutParser.parse(AllDashboard.LAYOUT)
            val layout = assertNotNull(result.layout, "all in $language: ${result.skipped}")
            assertTrue(result.skipped.isEmpty(), "all in $language was skipped: ${result.skipped}")
            assertEquals(Texts.Home.All.title, assertIs<SimpleChrome>(layout.chrome).title)
            assertTrue(layout.sections.isNotEmpty())
        }
    }

    @Test
    fun aTextWithQuotesDoesNotBreakTheLayout() {
        assertEquals("""Tu tienda, \"a la mano\" \\ siempre""", json("""Tu tienda, "a la mano" \ siempre"""))
    }

    private fun <T : Any> assertNotNull(value: T?, message: String): T = value ?: throw AssertionError(message)
}
