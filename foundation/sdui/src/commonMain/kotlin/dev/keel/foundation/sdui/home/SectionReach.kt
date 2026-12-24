package dev.keel.foundation.sdui.home

import dev.keel.foundation.designsystem.model.SectionTitleModel

/*
 * What is hidden is removed piece by piece, once the screen is complete (the server's layout, what the app fills in and
 * what it features). There is a single rule, the same for every section:
 *
 * - What opens something hidden goes away: a card, a row, a tile, a chip.
 * - What it lives next to stays. A title only loses its link; a card that also carries other rows keeps them.
 * - A section goes away only if nothing is left in it.
 *
 * Every type has to say what it opens: the base's in the `when` below, a project's in [SectionKind.without]. A new type
 * does not compile until it does.
 */

/** This section without what opens something [hidden]; null if nothing is left of it. */
fun HomeSection.without(hidden: (action: String) -> Boolean): HomeSection? =
    if (this is BaseSection) withoutHidden(hidden) else SectionKinds.of(this).let { if (it == null) this else it.without(this, hidden) }

/** Each section without what is [hidden]; the ones left with nothing are gone. */
fun List<HomeSection>.without(hidden: (action: String) -> Boolean): List<HomeSection> = mapNotNull { it.without(hidden) }

/** The title stays without its link: it also names what is still there. */
fun SectionTitleModel.without(hidden: (action: String) -> Boolean): SectionTitleModel =
    if (hidden.covers(action)) copy(action = null) else this

/** Does [action] open something hidden? With no action it opens nothing, so it is not hidden. */
fun ((String) -> Boolean).covers(action: String?): Boolean = !action.isNullOrBlank() && this(action)

/** The [items] left without what is hidden, passed to [build]; null if there were some and none is left. */
inline fun <T, R : Any> ((String) -> Boolean).keep(items: List<T>, action: (T) -> String?, build: (List<T>) -> R): R? {
    val left = items.filterNot { covers(action(it)) }
    return if (left.isEmpty() && items.isNotEmpty()) null else build(left)
}

@Suppress("CyclomaticComplexMethod") // One line per type: it is the list of what each one opens.
private fun BaseSection.withoutHidden(hidden: (String) -> Boolean): HomeSection? = when (this) {
    // A single thing: it is there or it is not.
    is InfoRowSection -> takeUnless { hidden.covers(row.action) }
    is CampaignBannerSection -> takeUnless { hidden.covers(banner.action) }
    is LiveCardSection -> takeUnless { hidden.covers(card.action) }?.copy(header = header?.without(hidden))
    is SearchPromptSection -> takeUnless { hidden.covers(prompt.action) }
    is NoticeStripSection -> takeUnless { hidden.covers(strip.action) }
    is NextLinkSection -> takeUnless { hidden.covers(link.action) }

    // Lists: what is left of them.
    is ChipRowSection -> hidden.keep(items, { it.action }) { copy(items = it, header = header?.without(hidden)) }
    is StoreCarouselSection -> hidden.keep(items, { it.action }) { copy(items = it, header = header.without(hidden)) }
    is BannerCarouselSection -> hidden.keep(items, { it.action }) { copy(items = it, header = header?.without(hidden)) }
    is StreamListSection -> hidden.keep(items, { it.action }) { copy(items = it, header = header?.without(hidden)) }
    is ArticleCarouselSection -> hidden.keep(items, { it.action }) { copy(items = it, header = header?.without(hidden)) }
    is NoticeListSection -> hidden.keep(items, { it.action }) { copy(items = it, header = header?.without(hidden)) }
    is NumberedListSection -> hidden.keep(items, { it.action }) { copy(items = it, header = header?.without(hidden)) }
    is ResourceListSection -> hidden.keep(items, { it.action }) { copy(items = it, header = header?.without(hidden)) }
    is TileGridSection -> hidden.keep(tiles, { it.action }) { copy(tiles = it, header = header?.without(hidden)) }
    is OptionGroupSection -> hidden.keep(items, { it.action }) { copy(items = it) }
    is CardListSection -> hidden.keep(items, { it.action }) { copy(items = it, header = header?.without(hidden)) }

    // Cards that carry several things.
    is TopicCardSection -> withoutHidden(hidden)
    is ChipGroupSection -> withoutHidden(hidden)
    is ContactCardSection -> withoutHidden(hidden)
    is ShortcutCardsSection -> withoutHidden(hidden)
    is TabsSection -> withoutHidden(hidden)

    // They open nothing of their own.
    is SlotSection, is RichTextSection, is AccordionSection, is HighlightSection, is PeopleListSection -> this
}

private fun TopicCardSection.withoutHidden(hidden: (String) -> Boolean): TopicCardSection? {
    val chips = card.chips.filterNot { hidden.covers(it.action) }
    return when {
        !hidden.covers(card.action) -> copy(card = card.copy(chips = chips))
        chips.isEmpty() -> null
        else -> copy(card = card.copy(chips = chips, action = null, linkLabel = null))
    }
}

private fun ChipGroupSection.withoutHidden(hidden: (String) -> Boolean): ChipGroupSection? {
    val left = groups.mapNotNull { group -> hidden.keep(group.chips, { it.action }) { group.copy(chips = it) } }
    return if (left.isEmpty() && groups.isNotEmpty()) null else copy(groups = left)
}

private fun ContactCardSection.withoutHidden(hidden: (String) -> Boolean): ContactCardSection? {
    val offered = listOfNotNull(card.primary) + card.links
    return hidden.keep(offered, { it.action }) { left ->
        copy(card = card.copy(primary = card.primary?.takeIf { it in left }, links = card.links.filter { it in left }))
    }
}

/** The shortcuts, what you last opened in each and what goes first are separate things in the same section. */
private fun ShortcutCardsSection.withoutHidden(hidden: (String) -> Boolean): ShortcutCardsSection? {
    val left = copy(
        header = header?.without(hidden),
        items = items.filterNot { hidden.covers(it.action) }.map { if (hidden.covers(it.recent?.action)) it.copy(recent = null) else it },
        lead = lead?.takeUnless { hidden.covers(it.action) },
    )
    return left.takeUnless { it.items.isEmpty() && it.lead == null }
}

private fun TabsSection.withoutHidden(hidden: (String) -> Boolean): TabsSection? {
    val left = tabs.mapNotNull { tab ->
        val sections = tab.sections.without(hidden)
        if (sections.isEmpty() && tab.sections.isNotEmpty()) null else tab.copy(sections = sections)
    }
    return if (left.isEmpty() && tabs.isNotEmpty()) null else copy(tabs = left)
}
