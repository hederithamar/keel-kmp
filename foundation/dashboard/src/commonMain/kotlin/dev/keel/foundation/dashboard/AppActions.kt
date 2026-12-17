package dev.keel.foundation.dashboard

import dev.keel.foundation.model.ActionUri

/**
 * Which actions the running app knows how to open. Server-built screens are the same in every app of the project,
 * but each app only ships its own modules: **what the app cannot open is not drawn**. A button, a tile or a row whose
 * `action` does not open is removed when the screen is read (like those of a switched-off section), and the
 * navigation bar with fewer than two destinations, the bottom search and the top title that opens something
 * (`location` with `action`) are removed if the app does not open them.
 *
 * Each app provides it in its graph (`@Provides`); without it, the app opens everything.
 */
class AppActions(private val opens: (action: String) -> Boolean = { true }) {

    /** Whether [action] can be opened here; what the dashboard itself resolves ([OWN]) always can. */
    fun opens(action: String): Boolean = action in OWN || opens.invoke(action)

    private companion object {
        /** "top": the destination you are already on goes back to the top (HubDashboard); it does not leave the screen. */
        val OWN = setOf("top")
    }
}

/** What is drawn according to [AppActions]: without two destinations there is no navigation; without search, it is not offered. */
internal fun ScreenLayout.withinReach(actions: AppActions): ScreenLayout {
    val hub = chrome as? HubChrome ?: return this
    return copy(
        chrome = hub.copy(
            nav = hub.nav.takeIf { it.size >= MIN_NAV }.orEmpty(),
            searchBar = actions.opens(hub.bottomBar.search?.action ?: ActionUri.SEARCH),
        ),
    )
}

/** A navigation with a single destination leads nowhere. */
private const val MIN_NAV = 2
