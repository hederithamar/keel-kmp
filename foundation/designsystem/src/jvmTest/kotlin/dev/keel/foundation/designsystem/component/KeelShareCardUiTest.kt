package dev.keel.foundation.designsystem.component

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.model.ArticleCardModel
import dev.keel.foundation.designsystem.model.CardArtModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * "To share": the card is vertical like the image that gets shared, without a label when the text already says it, and
 * a phrase that is not a quote goes without «».
 */
@OptIn(ExperimentalTestApi::class)
class KeelShareCardUiTest {
    @Test
    fun thePhraseGoesVerticalWithItsFooterAndWithoutALabel() = runComposeUiTest {
        var opened = false
        setContent {
            KeelTheme {
                KeelShareCard(
                    ArticleCardModel(
                        id = "calma", title = "Descanso", category = "Frase del día · 2", action = "screen/calma",
                        quote = "«Quien descansa a tiempo llega más lejos que quien corre sin parar.»", design = "cuaderno",
                        quoted = false,
                        art = CardArtModel(footer = "Ana Pérez · 1/2", signature = "Keel"),
                    ),
                    onClick = { opened = true },
                )
            }
        }
        val art = onNodeWithText("Ana Pérez · 1/2").assertIsDisplayed()
        onNodeWithText("Descanso").assertIsDisplayed()
        onNodeWithText("FRASE DEL DÍA · 2").assertIsDisplayed().performClick()
        assertTrue(opened)
        assertTrue(art.getBoundsInRoot().bottom > 120.dp, "the image is taller than wide (4:5)")
    }

    @Test
    fun aPhraseCarriesNoGuillemets() = runComposeUiTest {
        setContent {
            KeelTheme {
                KeelShareCard(
                    ArticleCardModel(
                        id = "f", title = "Paciencia", category = "Frase", quote = "Lo bueno toma su tiempo.", design = "olas",
                        quoted = false, art = CardArtModel(footer = "Luis Mora", signature = "Keel"),
                    ),
                    onClick = {},
                )
            }
        }
        onNodeWithText("Lo bueno toma su tiempo.").assertIsDisplayed()
    }

    @Test
    fun aProjectCanDrawItsOwnArt() = runComposeUiTest {
        setContent {
            KeelTheme {
                KeelShareCard(
                    ArticleCardModel(id = "f", title = "Paciencia", category = "Frase", quote = "Lo bueno toma su tiempo."),
                    onClick = {},
                ) { androidx.compose.material3.Text("Mi imagen", it) }
            }
        }
        onNodeWithText("Mi imagen").assertIsDisplayed()
        onNodeWithText("Paciencia").assertIsDisplayed()
    }
}
