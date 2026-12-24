package dev.keel.foundation.dashboard

import dev.keel.foundation.designsystem.model.CampaignHeroModel
import dev.keel.foundation.designsystem.model.HubNavItemModel
import dev.keel.foundation.designsystem.model.SearchBarModel
import dev.keel.foundation.sdui.home.covers
import dev.keel.foundation.sdui.home.without

/**
 * The screen without what opens something [hidden], frame and sections, by the single rule of
 * `foundation:sdui` › `SectionReach.kt`. It is asked once the screen is **complete**: with what the server sends, what
 * each [ScreenSlot] fills in and what the app features. Filtering earlier leaves in whatever is added afterwards.
 */
internal fun ScreenLayout.without(hidden: (action: String) -> Boolean): ScreenLayout =
    copy(chrome = chrome.without(hidden), sections = sections.without(hidden))

/** Each destination that is hidden gives its place to the one that replaces it ([HubNavItemModel.whenHidden]). */
internal fun ScreenLayout.withReplacedNav(hidden: (action: String) -> Boolean): ScreenLayout {
    val hub = chrome as? HubChrome ?: return this
    return copy(chrome = hub.copy(nav = hub.nav.map { item -> item.whenHidden?.takeIf { hidden.covers(item.action) } ?: item }))
}

private fun ScreenChrome.without(hidden: (String) -> Boolean): ScreenChrome = when (this) {
    is SimpleChrome -> this
    is HubChrome -> copy(
        hero = hero?.reachable(hidden),
        featured = featured.filterNot { hidden.covers(it.action) }.map { it.withoutSecondary(hidden) },
        // The title on top that opens something hidden goes too: it names what is hidden (your branch).
        location = location?.takeUnless { hidden.covers(it.action) },
        verticals = verticals.filterNot { hidden.covers(it.action) },
        nav = nav.filterNot { hidden.covers(it.action) },
        navMore = navMore.takeUnless { hidden.covers(it) },
        bottomBar = bottomBar.copy(
            search = bottomBar.search?.takeUnless { hidden.covers(it.action) }?.withoutHints(hidden),
            notice = bottomBar.notice?.takeUnless { hidden.covers(it.action) },
        ),
    )
}

/** A hint that suggests something hidden is not shown ("Find a store near you"). */
private fun SearchBarModel.withoutHints(hidden: (String) -> Boolean): SearchBarModel {
    val shown = hints.indices.filterNot { hidden.covers(hintOpens.getOrNull(it)) }
    return if (shown.size == hints.size) this else copy(hints = shown.map(hints::get), hintOpens = shown.map { hintOpens.getOrNull(it).orEmpty() })
}

/**
 * The cover without what is hidden. If its main button goes but it has another one with its own label ("I have a code"),
 * that one takes its place: it is a separate thing and may have no other way in.
 */
private fun CampaignHeroModel.reachable(hidden: (String) -> Boolean) = when {
    !hidden.covers(action) -> withoutSecondary(hidden)
    secondaryLabel.isNullOrBlank() || secondaryAction.isNullOrBlank() || hidden.covers(secondaryAction) -> null
    else -> copy(action = secondaryAction, ctaLabel = secondaryLabel, secondaryAction = null, secondaryLabel = null, secondaryIcon = null)
}

/** The cover's second button (e.g. sharing it) is its own thing: the cover stays without it. */
private fun CampaignHeroModel.withoutSecondary(hidden: (String) -> Boolean) =
    if (hidden.covers(secondaryAction)) copy(secondaryAction = null) else this
