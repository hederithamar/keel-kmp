package dev.keel.apps.shell

import dev.keel.feature.login.api.LoginDesign
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Multibinds

/** Without a design contributed, the set stays empty and sign-in is the base's. */
@ContributesTo(AppScope::class)
interface LoginDesignBindings {
    @Multibinds(allowEmpty = true)
    val loginDesigns: Set<LoginDesign>
}

/** The project's sign-in, or null. Like the look ([onlyLook]), two are a mistake and it says so. */
internal fun onlyLoginDesign(designs: Set<LoginDesign>): LoginDesign? {
    check(designs.size <= 1) { "An app has a single LoginDesign, and ${designs.size} were contributed" }
    return designs.firstOrNull()
}
