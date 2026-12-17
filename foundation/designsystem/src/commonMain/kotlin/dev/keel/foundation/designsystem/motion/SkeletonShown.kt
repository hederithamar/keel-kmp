package dev.keel.foundation.designsystem.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Which screens have already shown their skeleton. When the data arrives, that screen's content takes the skeleton's
 * place without its entrance ([appearIn] starts transparent): if it entered, between the skeleton being removed and the
 * content appearing the screen would look blank for an instant. A screen that opens with its data already saved did not show a
 * skeleton and its content enters as usual.
 *
 * The screen is its navigation entry (`LocalLifecycleOwner`: each destination has its own, also inside a
 * list), and it is forgotten when the entry is destroyed.
 */
internal object SkeletonShown {
    private val owners = mutableSetOf<LifecycleOwner>()

    fun mark(owner: LifecycleOwner) {
        if (owner.lifecycle.currentState == Lifecycle.State.DESTROYED) return
        if (owners.add(owner)) {
            owner.lifecycle.addObserver(object : LifecycleEventObserver {
                override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
                    if (event == Lifecycle.Event.ON_DESTROY) {
                        owners.remove(owner)
                        owner.lifecycle.removeObserver(this)
                    }
                }
            })
        }
    }

    fun was(owner: LifecycleOwner): Boolean = owner in owners
}

/** Called by each skeleton: its screen has already shown it. */
@Composable
internal fun MarkSkeletonShown() {
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        SkeletonShown.mark(owner)
        onDispose { }
    }
}

/** Whether the asker's screen has already shown its skeleton (its content does not enter again). */
@Composable
internal fun skeletonWasShown(): Boolean = SkeletonShown.was(LocalLifecycleOwner.current)
