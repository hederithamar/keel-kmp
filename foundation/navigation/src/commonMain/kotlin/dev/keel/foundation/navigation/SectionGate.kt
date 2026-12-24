package dev.keel.foundation.navigation


/**
 * The checkpoint for sections switched off from the server when navigating. A switched-off section does not open from
 * anywhere: neither from home nor from inside another feature (a list → a switched-off
 * screen). That is why everything opens with [Navigator.go], which goes through here. Each app connects it at startup.
 */
object SectionGate {
    /**
     * Which action opens each route (`notices`, `screen/bienvenida`…), with the keys of the server's sections file. Each
     * app sets it, since it knows its routes; without it nothing is checked.
     */
    var routeAction: (route: Any) -> String? = { null }

    /**
     * If the action is switched off, it notifies (the sheet with its message appears) and returns true. The app puts
     * `SectionLocks.intercept` (`foundation:domain`) here; without it nothing is switched off.
     */
    var intercept: (action: String?) -> Boolean = { false }

    /**
     * Is what [action] opens hidden (`SectionLocks.isHidden`)? For an app where the hub gives its place to another destination
     * (`whenHidden` in the layout's `nav`). The app connects it at startup; without it nothing is hidden.
     */
    var hides: (action: String) -> Boolean = { false }

    /** If [route]'s section is switched off, it notifies and returns true: it does not open. */
    fun blocks(route: Any): Boolean = intercept(routeAction(route))
}
