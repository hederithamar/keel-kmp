package dev.keel.foundation.navigation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey

/**
 * The app's navigation: a stack of routes ([stack]) and the few ways to move it. The stack is a normal list that
 * Compose observes; whoever draws (`NavDisplay`, in `apps:shell`) shows the top one.
 *
 * A feature does not receive it: its exits are callbacks, and the app decides with this where they lead.
 *
 * Everything that opens goes through [go], which checks two things: that the section is not switched off ([SectionGate])
 * and that the current screen has already finished appearing ([settled]). That way a double tap does not open two
 * screens nor, on "back", also pop the one below.
 */
@Stable
class Navigator(stack: MutableList<NavKey> = mutableStateListOf()) {
    private var routes: MutableList<NavKey> by mutableStateOf(stack)

    /** The stack, from the first screen to the one in view (a copy: it does not change in your hands). */
    val stack: List<NavKey> get() = routes.toList()

    /** The screen in view; null before the app sets the first one. */
    val current: NavKey? get() = routes.lastOrNull()

    /** The screen below the one in view; null if there is nowhere to go back to. */
    val previous: NavKey? get() = routes.getOrNull(routes.lastIndex - 1)

    /**
     * Whether the screen in view has finished appearing. Whoever draws sets it; while a transition runs it is false and
     * [go], [back] and the others do nothing.
     */
    var settled: Boolean by mutableStateOf(true)

    /** Connects the stack the app saves and restores (`rememberNavBackStack`). */
    fun attach(stack: MutableList<NavKey>) {
        routes = stack
    }

    /** Opens [route] on top. Does nothing if it is already in view, if its section is switched off or mid-transition. */
    fun go(route: NavKey): Boolean {
        if (!settled || current == route) return false
        if (SectionGate.blocks(route)) return false
        routes.add(route)
        return true
    }

    /** Goes back one screen. It never leaves the stack empty. */
    fun back(): Boolean {
        if (!settled) return false
        return pop()
    }

    /**
     * Same as [back] without waiting for the screen to finish appearing: for the system's back button and gesture, which
     * report when their own animation has already run, and to close a sheet before opening something else.
     */
    fun pop(): Boolean {
        if (routes.size <= 1) return false
        routes.removeAt(routes.lastIndex)
        return true
    }

    /** Goes back to [route] (it ends up in view). If it is not in the stack, it does nothing. */
    fun backTo(route: NavKey): Boolean = backTo { it == route }

    /**
     * Goes back to the last screen in the stack that matches [match] (it ends up in view): e.g. the lesson, whichever
     * course it belongs to. If none matches, it does nothing and returns false.
     */
    fun backTo(match: (NavKey) -> Boolean): Boolean {
        val at = routes.indexOfLast(match)
        if (at < 0 || at == routes.lastIndex) return false
        routes.subList(at + 1, routes.size).clear()
        return true
    }

    /**
     * Opens [route] directly on top of [base], removing whatever was between the two: that way a bar's destinations
     * do not pile on top of each other. If [base] is not in the stack, it opens [route] on top of whatever is there.
     */
    fun goOver(base: NavKey, route: NavKey): Boolean {
        if (!settled || current == route) return false
        if (SectionGate.blocks(route)) return false
        val at = routes.lastIndexOf(base)
        // First the new one enters and then what was in between leaves: the stack never loses its last screen.
        routes.add(route)
        if (at >= 0 && at + 1 < routes.lastIndex) routes.subList(at + 1, routes.lastIndex).clear()
        return true
    }

    /**
     * Opens [route] in place of the last screen that matches [replacing] (and whatever is on top of it): after
     * publishing, the form is swapped for what was published and "back" no longer returns to it. If none matches, it
     * opens [route] on top. If [route] is already right below, it goes back to it instead of repeating it. Without
     * [replacing], it swaps the screen in view.
     */
    fun goInstead(route: NavKey, replacing: (NavKey) -> Boolean = { it == current }): Boolean {
        if (!settled) return false
        if (SectionGate.blocks(route)) return false
        val at = routes.indexOfLast(replacing)
        // First the new one enters and then what was in between leaves: the stack never loses its last screen.
        routes.add(route)
        if (at >= 0) routes.subList(at, routes.lastIndex).clear()
        if (routes.size >= 2 && routes[routes.lastIndex - 1] == route) routes.removeAt(routes.lastIndex)
        return true
    }

    /** Leaves [route] as the only screen (after signing in, signing out or when startup finishes). */
    fun replaceAll(route: NavKey) {
        if (routes.size == 1 && current == route) return
        routes.add(route)
        routes.subList(0, routes.lastIndex).clear()
    }
}
