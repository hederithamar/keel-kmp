package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import dev.keel.foundation.designsystem.layout.LocalSideNav
import dev.keel.foundation.designsystem.model.HubNavItemModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

/** The header with a search field: it shrinks when scrolling down and when searching, and the field never goes away. */
@OptIn(ExperimentalTestApi::class)
class KeelSearchScaffoldUiTest {
    private val list = LazyListState()
    private val searching = mutableStateOf(false)

    @androidx.compose.runtime.Composable
    private fun Screen() = KeelTheme {
        Box(Modifier.size(390.dp, 800.dp)) {
            KeelSearchScaffold(
                title = "Catálogo", eyebrow = "339 productos", onBack = {}, searching = searching.value, listState = list,
                field = { KeelSearchField("", {}, "Número", onBrand = true, modifier = Modifier.testTag("field")) },
            ) { items(60) { Text("Row $it", Modifier.height(56.dp)) } }
        }
    }

    @Test
    fun theSearchFieldStaysFixedWhenScrollingDown() = runComposeUiTest {
        setContent { Screen() }
        val before = onNodeWithTag("field").getBoundsInRoot()
        // Nothing is covered on entry: the first row goes below the field.
        assertTrue(onNodeWithText("Row 0").getBoundsInRoot().top >= before.bottom)
        runOnIdle { runBlocking { list.scrollToItem(30) } }
        onNodeWithTag("field").assertIsDisplayed()
        val after = onNodeWithTag("field").getBoundsInRoot()
        assertTrue(after.top < before.top)
        assertEquals(8f, after.top.value, 1f)
        // The row that was jumped to is in view, below the header.
        assertTrue(onNodeWithText("Row 29").getBoundsInRoot().top >= after.bottom)
    }

    @Test
    fun whenSearchingItShrinksByItself() = runComposeUiTest {
        setContent { Screen() }
        runOnIdle { searching.value = true }
        waitForIdle()
        assertEquals(8f, onNodeWithTag("field").getBoundsInRoot().top.value, 1f)
        assertTrue(onNodeWithText("Row 0").getBoundsInRoot().top.value < 90f)
    }

    /** The top action shows with the header open and goes away, untappable, when searching. */
    @Test
    fun theActionGoesAwayWithTheTitlesWhenSearching() = runComposeUiTest {
        setContent {
            KeelTheme {
                Box(Modifier.size(390.dp, 800.dp)) {
                    KeelSearchScaffold(
                        title = "¿Qué buscas?", eyebrow = "Catálogo", onBack = {}, searching = searching.value, listState = list,
                        motif = MOTIF_HIGHLIGHT,
                        action = { Text("Reina-Valera 1909", Modifier.testTag("action")) },
                        field = { KeelSearchField("", {}, "Un producto", onBrand = true, modifier = Modifier.testTag("field")) },
                    ) { items(60) { Text("Row $it", Modifier.height(56.dp)) } }
                }
            }
        }
        onNodeWithTag("action").assertIsDisplayed()
        // At the top right, over the title and not on top of the field.
        assertTrue(onNodeWithTag("action").getBoundsInRoot().bottom <= onNodeWithTag("field").getBoundsInRoot().top)
        runOnIdle { searching.value = true }
        waitForIdle()
        onNodeWithTag("action").assertIsNotDisplayed()
    }

    /** In dark the brand and the surface are the same blue: the field cannot get lost in the header. */
    @Test
    fun theFieldStandsOutFromTheHeaderInLightAndDark() {
        listOf(false, true).forEach { dark ->
            runComposeUiTest {
                var brand = Color.Unspecified
                setContent {
                    KeelTheme(darkTheme = dark) {
                        brand = KeelTheme.colors.brand.color
                        Box(Modifier.width(300.dp).background(brand)) {
                            KeelSearchField("", {}, "Buscar", Modifier.testTag("field"), onBrand = true)
                        }
                    }
                }
                val image = onNodeWithTag("field").captureToImage().toPixelMap()
                assertTrue(image[image.width / 2, image.height / 5] != brand, "dark=$dark")
            }
        }
    }

    /** For a screen reader the field is called like its hint, empty and with text. */
    @Test
    fun theFieldHasANameForTheScreenReader() = runComposeUiTest {
        val query = mutableStateOf("")
        setContent { KeelTheme { KeelSearchField(query.value, { query.value = it }, "Name or place") } }
        val field = onNode(hasSetTextAction())
        field.assertContentDescriptionEquals("Name or place")
        field.performTextInput("nor")
        field.assertContentDescriptionEquals("Name or place")
    }

    @Test
    fun theHandleReachesTheFirstAndTheLast() {
        assertEquals(0, fastScrollTarget(0f, 339))
        assertEquals(338, fastScrollTarget(1f, 339))
        assertEquals(0, fastScrollTarget(0.5f, 0))
    }

    @androidx.compose.runtime.Composable
    private fun ScreenWithBar(sideNav: Boolean, list: LazyListState) = CompositionLocalProvider(LocalSideNav provides sideNav) {
        KeelTheme {
            Box(Modifier.size(390.dp, 800.dp)) {
                KeelSearchScaffold(
                    title = "Catalog", eyebrow = "339 products", onBack = {}, searching = false, listState = list,
                    field = { KeelSearchField("", {}, "Number", onBrand = true, modifier = Modifier.testTag("field")) },
                    action = { Text("Sort", Modifier.testTag("action")) },
                    bar = { collapse ->
                        KeelHubMorphBar(
                            title = "Downtown", userName = "Ana", onTitleClick = {}, onSelect = {}, onProfileClick = {}, progress = collapse,
                            items = listOf(HubNavItemModel(id = "a", title = "One"), HubNavItemModel(id = "b", title = "Two")), selectedId = "b",
                            modifier = Modifier.testTag("bar"),
                        )
                    },
                ) { items(60) { Text("Row $it", Modifier.height(56.dp)) } }
            }
        }
    }

    /** As a hub destination: the bar takes the arrow's place, the field goes below it and the action below the field. */
    @Test
    fun withTheHubBarNothingOverlapsOpenOrShrunk() = listOf(false, true).forEach { sideNav ->
        runComposeUiTest {
            val list = LazyListState()
            setContent { ScreenWithBar(sideNav, list) }
            fun bounds(tag: String) = onNodeWithTag(tag).getBoundsInRoot()
            assertTrue(onNodeWithText("339 products", ignoreCase = true).getBoundsInRoot().top >= bounds("bar").bottom, "sideNav=$sideNav")
            assertTrue(bounds("action").top >= bounds("field").bottom)
            assertTrue(onNodeWithText("Row 0").getBoundsInRoot().top >= bounds("action").bottom)
            runOnIdle { runBlocking { list.scrollToItem(30) } }
            waitForIdle()
            assertTrue(bounds("field").top >= bounds("bar").bottom, "sideNav=$sideNav: field ${bounds("field")}, bar ${bounds("bar")}")
            assertTrue(onNodeWithText("Row 29").getBoundsInRoot().top >= bounds("field").bottom)
        }
    }
}
