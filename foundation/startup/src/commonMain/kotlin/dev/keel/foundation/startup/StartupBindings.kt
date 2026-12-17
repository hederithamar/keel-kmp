package dev.keel.foundation.startup

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Multibinds
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

/** Declares the Set so that the graph compiles even if an app contributes no initializers. */
@ContributesTo(AppScope::class)
interface StartupMultibindings {
    @Multibinds(allowEmpty = true)
    val initializers: Set<Initializer>
}

/**
 * Contributes the runner to the graph. The Set is built from what each module included in the app contributes:
 * an app collects those of the modules it includes, and no others.
 */
@BindingContainer
@ContributesTo(AppScope::class)
object StartupBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideStartupRunner(initializers: Set<Initializer>): StartupRunner = StartupRunner(initializers)
}
