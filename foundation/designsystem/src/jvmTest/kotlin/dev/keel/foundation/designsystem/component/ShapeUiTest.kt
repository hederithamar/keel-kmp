package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.keel.foundation.common.MotionPreference
import dev.keel.foundation.designsystem.model.ArticleCardModel
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.model.CampaignHeroModel
import dev.keel.foundation.designsystem.model.MediaModel
import dev.keel.foundation.designsystem.model.ShortcutCardModel
import dev.keel.foundation.designsystem.model.ShortcutRecentModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * What is about **shape** and a flow test cannot read (whether a text is cut off, how big a button is, how it looks
 * in dark or without motion). It is the same code on Android, iOS and desktop, so here it holds for all three.
 */
@OptIn(ExperimentalTestApi::class)
class ShapeUiTest {
    /** Is that node's text cut off ("…" or overflowing)? */
    private fun ComposeUiTest.isCutOff(text: String): Boolean {
        val results = mutableListOf<TextLayoutResult>()
        onNodeWithText(text, substring = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return results.first().hasVisualOverflow
    }

    // --- long text ----------------------------------------------------------------------------------------------------

    private val longText = "Haz las cosas con calma, un paso a la vez y sin prisa, revisando lo que llevas y pidiendo ayuda cuando la " +
        "necesites. Al final del día lo que cuenta es haber avanzado un poco más que ayer, con paciencia y con orden, sin dejar " +
        "a nadie atrás."

    @Test
    fun aLongTextFitsWholeWithoutBeingCut() = runComposeUiTest {
        setContent {
            KeelTheme {
                // The banner height on a small phone (360 × 420).
                Box(Modifier.width(360.dp).height(420.dp)) {
                    KeelCampaignHero(CampaignHeroModel(id = "v", media = MediaModel(), eyebrow = "LA FRASE DE HOY", title = longText,
                        subtitle = "Ana Pérez · Centro", ctaLabel = "Leer más"), onClick = {}, scrollProgress = { 0f })
                }
            }
        }
        onNodeWithText("Haz las cosas con calma", substring = true).assertIsDisplayed()
        assertFalse(isCutOff("Haz las cosas con calma"), "the long text is cut off")
        onNodeWithText("Ana Pérez · Centro").assertIsDisplayed()
        onNodeWithText("Leer más").assertIsDisplayed()
    }

    // --- quotes in cards ----------------------------------------------------------------------------------------------

    private fun ComposeUiTest.fontSize(text: String): Float {
        val results = mutableListOf<TextLayoutResult>()
        onNodeWithText(text, substring = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return results.first().layoutInput.style.fontSize.value
    }

    @Test
    fun aCardQuoteFitsWholeAndOnlyTheLongOneShrinksItsFont() = runComposeUiTest {
        val short = "Hoy es un buen día para empezar; lo demás llega con el tiempo."
        setContent {
            KeelTheme {
                Column {
                    KeelArticleCard(ArticleCardModel(id = "a", title = "Corta", quote = short), onClick = {})
                    KeelArticleCard(ArticleCardModel(id = "b", title = "Larga", quote = longText), onClick = {})
                }
            }
        }
        assertFalse(isCutOff("Hoy es un buen día"), "the short quote is cut off")
        assertFalse(isCutOff("Haz las cosas con calma"), "the long quote is cut off")
        assertEquals(17f, fontSize("Hoy es un buen día"))
        assertTrue(fontSize("Haz las cosas con calma") in 11f..16f, "font size: ${fontSize("Haz las cosas con calma")}")
    }

    @Test
    fun theLongestPhraseFitsInAllDesigns() = Designs.forEach { d ->
        runComposeUiTest {
            setContent { KeelTheme { KeelArticleCard(ArticleCardModel(id = d.id, title = "Larga", quote = longText, design = d.id), onClick = {}) } }
            assertFalse(isCutOff("Haz las cosas con calma"), "it is cut off in ${d.id}")
        }
    }

    /** With a centered design: the short quote stays centered and the long one goes to the left (not bunched up). */
    @Test
    fun aLongQuoteIsAlignedLeft() = runComposeUiTest {
        val short = "Hoy es un buen día para empezar; lo demás llega con el tiempo."
        setContent {
            KeelTheme {
                Column {
                    KeelArticleCard(ArticleCardModel(id = "a", title = "Corta", quote = short, design = "noche"), onClick = {})
                    KeelArticleCard(ArticleCardModel(id = "b", title = "Larga", quote = longText, design = "noche"), onClick = {})
                }
            }
        }
        fun alignment(text: String): TextAlign {
            val results = mutableListOf<TextLayoutResult>()
            onNodeWithText(text, substring = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
            return results.first().layoutInput.style.textAlign
        }
        assertEquals(TextAlign.Center, alignment("Hoy es un buen día"))
        assertEquals(TextAlign.Start, alignment("Haz las cosas con calma"))
        assertFalse(isCutOff("Haz las cosas con calma"), "the long quote is cut off")
    }

    /** The three sharing formats, on a small phone (300 dp wide; the story is narrower). */
    @Test
    fun whenSharingTheLongestPhraseFitsWithItsFooterInAllDesigns() = Designs.forEach { d ->
        listOf(180 to 320, 300 to 300, 260 to 325).forEach { (widthDp, heightDp) ->
            runComposeUiTest {
                setContent {
                    KeelTheme {
                        QuoteArt(longText, d, (widthDp * 0.1f).sp, (widthDp * 0.04f).sp, Modifier.width(widthDp.dp).height(heightDp.dp), QuoteArtCaption("Ana Pérez · Centro", "Keel", 10.sp))
                    }
                }
                assertFalse(isCutOff("Haz las cosas con calma"), "it is cut off in ${d.id} at $widthDp × $heightDp")
                onNodeWithText("Ana Pérez · Centro").assertIsDisplayed()
            }
        }
    }

    /** The phrase card on a small phone: compact, taller if the phrase is long. */
    @Test
    fun inTheCardTheLongestPhraseFitsWithItsFooter() = Designs.forEach { d ->
        val widthDp = 300
        runComposeUiTest {
            setContent {
                KeelTheme {
                    QuoteArt(
                        longText, d, (widthDp * 0.05f).sp, (widthDp * 0.03f).sp,
                        Modifier.width(widthDp.dp).height((widthDp / quoteCardRatio(longText.length)).dp),
                        QuoteArtCaption("Ana Pérez · Centro", "Keel", 11.sp),
                    )
                }
            }
            assertFalse(isCutOff("Haz las cosas con calma"), "it is cut off in ${d.id}")
            onNodeWithText("Ana Pérez · Centro").assertIsDisplayed()
        }
    }

    @Test
    fun theHeadlineBreaksAtTheFirstPhraseWithoutLosingText() {
        val headlineDesign = Designs.first { it.headline }
        assertEquals("«$longText»", headlineDesign.layoutText(longText).text)
        assertEquals("«Haz las cosas con calma, ".length, headlineEnd("«$longText»"))
        // With no punctuation midway there is no break: everything at the same size.
        assertEquals(0, headlineEnd("«Todo llega a su tiempo.»"))
    }

    // --- text-button -------------------------------------------------------------------------------------------------

    @Test
    fun theTextButtonTakesTheFullWidthLikeThePrimary() = runComposeUiTest {
        setContent {
            KeelTheme {
                Column(Modifier.width(320.dp)) {
                    KeelButton(ButtonModel("Sí, agregarla"), onClick = {}, modifier = Modifier.testTag("main"))
                    KeelButton(ButtonModel("Mejor no", style = ButtonStyle.Text), onClick = {}, modifier = Modifier.testTag("text"))
                    KeelButton(ButtonModel("¿No tienes cuenta? Crea una", style = ButtonStyle.Text, fullWidth = false), onClick = {}, modifier = Modifier.testTag("short"))
                }
            }
        }
        val main = onNodeWithTag("main").getUnclippedBoundsInRoot()
        val text = onNodeWithTag("text").getUnclippedBoundsInRoot()
        val short = onNodeWithTag("short").getUnclippedBoundsInRoot()
        // "Mejor no" ends up centered under the primary because it is the same width; the one that is not full width
        // (the login one) stays the size of its text.
        assertEquals(main.left, text.left)
        assertEquals(main.right, text.right)
        assertTrue(short.right - short.left < text.right - text.left, "the short button should not take the full width")
    }

    // --- shortcuts: dark mode and animations off ---------------------------------------------------------------------

    private val shortcuts = listOf(
        ShortcutCardModel(title = "Pedidos", subtitle = "12 este mes", icon = "list", action = "screen/pedidos", recent = ShortcutRecentModel("186", "Entrega en Centro", "screen/pedido-186")),
        ShortcutCardModel(title = "Catálogo", subtitle = "319 productos", icon = "book", action = "screen/catalogo", hint = "Busca por número"),
    )

    private fun ComposeUiTest.shortcutsShow(dark: Boolean, motion: MotionPreference) {
        val tapped = mutableListOf<String>()
        setContent {
            KeelTheme(darkTheme = dark, motion = motion) {
                Box(Modifier.width(360.dp)) { KeelShortcutCards(shortcuts, onAction = { tapped += it }) }
            }
        }
        waitForIdle()
        onNodeWithText("Pedidos").assertIsDisplayed()
        onNodeWithText("Catálogo").assertIsDisplayed()
        // "Back to": the number and title of the last thing you opened, and it opens it.
        onNodeWithText("186").assertIsDisplayed()
        assertFalse(onAllNodesWithText("Entrega en", substring = true).fetchSemanticsNodes().isEmpty())
        onNodeWithText("Busca por número").assertIsDisplayed()
        onNodeWithText("186").performClick()
        assertEquals(listOf("screen/pedido-186"), tapped)
    }

    @Test
    fun shortcutsInDarkMode() = runComposeUiTest { shortcutsShow(dark = true, motion = MotionPreference.Auto) }

    @Test
    fun shortcutsWithReducedAnimations() = runComposeUiTest { shortcutsShow(dark = false, motion = MotionPreference.Reduced) }

    @Test
    fun shortcutsWithAnimationsOff() = runComposeUiTest { shortcutsShow(dark = false, motion = MotionPreference.Off) }
}
