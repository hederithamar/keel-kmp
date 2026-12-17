package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Home's walkthrough and what's-new items mark sections with [tipAnchor]; a section further down, not yet composed,
 * is looked up with its [TipReveal]. After looking it up, [TipAnchors.bringIntoView] still places it fully in view.
 */
@OptIn(ExperimentalTestApi::class)
class KeelSpotlightUiTest {
    @Test
    fun afterLookingItUpItPlacesItFullyInView() = runComposeUiTest {
        val anchors = TipAnchors()
        var revealed = 0
        lateinit var list: LazyListState
        lateinit var scope: CoroutineScope
        setContent {
            KeelTheme {
                CompositionLocalProvider(LocalTipAnchors provides anchors) {
                    list = rememberLazyListState()
                    scope = rememberCoroutineScope()
                    // The lookup moves nothing: the section already peeks out cut off at the bottom (240–360 in 300 of height).
                    TipReveal("section:x") { revealed++ }
                    LazyColumn(Modifier.height(300.dp), state = list) {
                        items(10) { i ->
                            Box(Modifier.fillMaxWidth().height(120.dp).then(if (i == 2) Modifier.tipAnchor("section:x") else Modifier))
                        }
                    }
                }
            }
        }
        waitForIdle()
        assertEquals(0, list.firstVisibleItemIndex)
        assertEquals(0, list.firstVisibleItemScrollOffset)
        scope.launch { anchors.bringIntoView("section:x") }
        waitForIdle()
        assertEquals(1, revealed)
        assertTrue(list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 0, "the list scrolled down to show it fully")
    }

    @Test
    fun withoutLookingItUpItAlsoPlacesIt() = runComposeUiTest {
        val anchors = TipAnchors()
        lateinit var list: LazyListState
        lateinit var scope: CoroutineScope
        setContent {
            KeelTheme {
                CompositionLocalProvider(LocalTipAnchors provides anchors) {
                    list = rememberLazyListState()
                    scope = rememberCoroutineScope()
                    LazyColumn(Modifier.height(300.dp), state = list) {
                        items(10) { i ->
                            Box(Modifier.fillMaxWidth().height(120.dp).then(if (i == 2) Modifier.tipAnchor("section:x") else Modifier))
                        }
                    }
                }
            }
        }
        waitForIdle()
        scope.launch { anchors.bringIntoView("section:x") }
        waitForIdle()
        assertTrue(list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 0)
    }
}
