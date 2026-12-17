package dev.keel.foundation.dashboard

import dev.keel.foundation.designsystem.model.CampaignHeroModel
import dev.keel.foundation.navigation.FeatureEntry
import dev.keel.foundation.sdui.home.HomeSection
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Multibinds
import kotlinx.coroutines.flow.Flow

/**
 * What a feature contributes to have its home as a dashboard:
 * - [screenId]: the id used to request it from the server and to open it with `DashboardScreen(screenId)`.
 * - [fallback]: layout bundled in the app (same schema as the server's). It is used if the server fails or sends
 *   something this version does not understand, so the home is never empty.
 *   It is requested every time it is needed: if it carries app texts, they come out in the language of the moment.
 *
 * It is contributed with `@Provides @IntoSet`, like `FeatureEntry`.
 */
class DashboardDefinition(val screenId: String, private val layout: () -> String) {
    /** With a fixed layout (no app texts, or in a test). */
    constructor(screenId: String, fallback: String) : this(screenId, { fallback })

    val fallback: String get() = layout()
}

/**
 * Variables that a feature contributes to the server's layouts (`{{orders.pending|Sin pedidos}}`): the text is
 * resolved with [current] and resolved again every time [changes] emits. Contributed with `@Provides @IntoSet`.
 */
interface ScreenVariables {
    val changes: Flow<Unit>
    fun current(): Map<String, String>
}

/**
 * Fills a place in the layout (`{"type": "slot", "id": "mis-pedidos", "slot": "orders.mine"}`) with sections built
 * in the app, e.g. each person's orders. [sections] receives the layout section's id so that their ids do not
 * clash; it is requested again every time [changes] emits. Contributed with `@Provides @IntoSet`.
 */
interface ScreenSlot {
    val slot: String
    val changes: Flow<Unit>
    fun sections(sectionId: String): List<HomeSection>

    /** With the layout's `params` (e.g. a filter). If not overridden, it ignores them. */
    fun sections(sectionId: String, params: Map<String, String>): List<HomeSection> = sections(sectionId)

    /** An action from its own sections (e.g. dismissing a hint); true if it handled it. It goes before the feature's. */
    fun onAction(action: String): Boolean = false
}

/**
 * What the app features for a hub's carousel ([screenId], today `home`): it comes after what the layout features
 * (`HubChrome.featured`), with its dates, and is requested again every time [changes] emits. A project feature
 * contributes it with `@Provides @IntoSet`.
 */
interface ScreenFeatured {
    val screenId: String
    val changes: Flow<Unit>
    fun current(): List<CampaignHeroModel>
}

/** Declares the Sets so that an app without dashboards or verticals also compiles. */
@ContributesTo(AppScope::class)
interface DashboardBindings {
    @Multibinds(allowEmpty = true)
    val dashboardDefinitions: Set<DashboardDefinition>

    /** Installed verticals: the `hub` chrome matches them against the ones the server asks for. */
    @Multibinds(allowEmpty = true)
    val featureEntries: Set<FeatureEntry>

    @Multibinds(allowEmpty = true)
    val screenVariables: Set<ScreenVariables>

    @Multibinds(allowEmpty = true)
    val screenSlots: Set<ScreenSlot>

    @Multibinds(allowEmpty = true)
    val inboxes: Set<Inbox>

    @Multibinds(allowEmpty = true)
    val screenFeatured: Set<ScreenFeatured>

    @Multibinds(allowEmpty = true)
    val profileBadges: Set<ProfileBadge>

    /** The project's own section types (`foundation:sdui` › `SectionKind`). */
    @Multibinds(allowEmpty = true)
    val sectionKinds: Set<dev.keel.foundation.sdui.home.SectionKind<*>>

    /** The project's ways of drawing the base's types (`foundation:sdui` › `SectionStyle`). */
    @Multibinds(allowEmpty = true)
    val sectionStyles: Set<dev.keel.foundation.sdui.home.SectionStyle<*>>
}

/**
 * A dot on your avatar in the home bar while [shown] (today: there is something new you have not seen).
 * A feature contributes it with `@IntoSet`; an app without one has no dot.
 */
interface ProfileBadge {
    val shown: kotlinx.coroutines.flow.StateFlow<Boolean>
}

/**
 * An app inbox (e.g. notices): the `hub` home shows a bell with a dot while there are [unread] unread items, and
 * tapping it sends [action]. A feature contributes it with `@IntoSet`; an app without an inbox shows no bell.
 */
interface Inbox {
    val action: String
    val unread: kotlinx.coroutines.flow.StateFlow<Int>
}
