package dev.keel.foundation.designsystem.layout

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * "Scroll to the top of what I'm looking at": requested by tapping the status bar on iOS (the app installs it) or by tapping
 * the section you are already in again. The screen in front handles it, with [ScrollToTopEffect].
 */
object ScrollToTopRequests {
    private val requests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val events: SharedFlow<Unit> = requests.asSharedFlow()

    fun request() {
        requests.tryEmit(Unit)
    }
}

/** The list scrolls to the top when requested ([ScrollToTopRequests]), only if its screen is the one in front. */
@Composable
fun ScrollToTopEffect(listState: LazyListState) {
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(listState, owner) {
        ScrollToTopRequests.events.collect {
            if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) listState.animateScrollToItem(0)
        }
    }
}

/** The same for a scrolling column. */
@Composable
fun ScrollToTopEffect(scroll: ScrollState) {
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(scroll, owner) {
        ScrollToTopRequests.events.collect {
            if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) scroll.animateScrollTo(0)
        }
    }
}
