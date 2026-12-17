package dev.keel.foundation.dashboard

import dev.keel.foundation.common.Texts
import dev.keel.foundation.sdui.home.SectionKind
import dev.keel.foundation.sdui.home.SectionKinds
import dev.keel.foundation.sdui.home.SectionStyle
import dev.keel.foundation.startup.InitContext
import dev.keel.foundation.startup.InitPhase
import dev.keel.foundation.startup.Initializer
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding

/**
 * Installs the project's section types ([SectionKind]) and its ways of drawing the base's ones ([SectionStyle]),
 * contributed with `@IntoSet`, when the app opens, before any screen reads or draws a section. Without any, only the
 * base's types are read and drawn.
 */
@Inject
@ContributesIntoSet(AppScope::class, binding = binding<Initializer>())
class SectionKindsInitializer(
    private val kinds: Set<SectionKind<*>>,
    private val styles: Set<SectionStyle<*>>,
) : Initializer {
    override val id = "section-kinds"
    override val label: String get() = Texts.Dashboard.initializer
    override val phase = InitPhase.AppLaunch
    override val critical = true

    override suspend fun initialize(context: InitContext) {
        SectionKinds.install(kinds)
        SectionKinds.installStyles(styles)
    }
}
