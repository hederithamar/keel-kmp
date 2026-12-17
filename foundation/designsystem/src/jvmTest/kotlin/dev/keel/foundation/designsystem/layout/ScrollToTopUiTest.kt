package dev.keel.foundation.designsystem.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.motion.ThemeCurtainState
import dev.keel.foundation.designsystem.motion.rememberThemeCurtain
import dev.keel.foundation.designsystem.motion.themeCurtain
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ScrollToTopUiTest {
    @Test
    fun aRequestTakesTheListInFrontBackToItsStart() = runComposeUiTest {
        val state = LazyListState()
        setContent {
            ScrollToTopEffect(state)
            LazyColumn(state = state, modifier = Modifier.height(300.dp)) {
                items(50) { Text("Row $it", Modifier.height(60.dp)) }
            }
        }
        runOnIdle { kotlinx.coroutines.runBlocking { state.scrollToItem(30) } }
        waitForIdle()
        assertEquals(30, state.firstVisibleItemIndex)

        ScrollToTopRequests.request()
        waitUntil(timeoutMillis = 5_000) { state.firstVisibleItemIndex == 0 && state.firstVisibleItemScrollOffset == 0 }
    }

    @Test
    fun changingTheThemeEndsInTheNewOneWithNothingLeftOnTop() = runComposeUiTest {
        var wanted by mutableStateOf(false)
        lateinit var curtain: ThemeCurtainState
        setContent {
            curtain = rememberThemeCurtain(wanted)
            KeelTheme(darkTheme = curtain.dark) {
                Box(Modifier.fillMaxSize().themeCurtain(curtain)) { Text("Hello") }
            }
        }
        waitForIdle()
        assertEquals(false, curtain.dark)

        wanted = true
        waitUntil(timeoutMillis = 5_000) { curtain.dark && !curtain.covering }
        assertTrue(curtain.dark)
    }
}
