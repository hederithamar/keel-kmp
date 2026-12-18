package dev.keel.foundation.sdui.render

import dev.keel.foundation.designsystem.component.lockedBy
import dev.keel.foundation.designsystem.component.tipAnchor
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.motion.appearIn
import dev.keel.foundation.designsystem.motion.arrive
import dev.keel.foundation.designsystem.motion.rememberArrivalAfterSkeleton
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.component.KeelAccordion
import dev.keel.foundation.designsystem.component.KeelArticleCard
import dev.keel.foundation.designsystem.component.KeelChipGroup
import dev.keel.foundation.designsystem.component.KeelContactCard
import dev.keel.foundation.designsystem.component.KeelPeopleList
import dev.keel.foundation.designsystem.component.KeelResourceRow
import dev.keel.foundation.designsystem.component.KeelTileCarousel
import dev.keel.foundation.designsystem.component.KeelTileCircles
import dev.keel.foundation.designsystem.component.KeelTileGrid
import dev.keel.foundation.designsystem.component.KeelHighlight
import dev.keel.foundation.designsystem.component.KeelNextLink
import dev.keel.foundation.designsystem.component.KeelNumberedCard
import dev.keel.foundation.designsystem.component.KeelTopicCard
import dev.keel.foundation.designsystem.component.KeelCampaignBanner
import dev.keel.foundation.designsystem.component.KeelCard
import dev.keel.foundation.designsystem.component.KeelShortcutCards
import dev.keel.foundation.sdui.home.ShortcutCardsSection
import dev.keel.foundation.designsystem.motion.popIn
import dev.keel.foundation.designsystem.component.KeelLiveCard
import dev.keel.foundation.sdui.home.LiveCardSection
import dev.keel.foundation.sdui.home.StreamListSection
import dev.keel.foundation.designsystem.component.KeelStreamCarousel
import dev.keel.foundation.designsystem.component.KeelStreamList
import dev.keel.foundation.designsystem.component.KeelChip
import dev.keel.foundation.designsystem.component.KeelInfoRow
import dev.keel.foundation.designsystem.component.KeelPromoBanner
import dev.keel.foundation.designsystem.component.KeelRichBlock
import dev.keel.foundation.designsystem.component.KeelSectionTitle
import dev.keel.foundation.designsystem.component.KeelStoreCard
import dev.keel.foundation.designsystem.model.ChipModel
import dev.keel.foundation.designsystem.model.TileLayout
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.sdui.home.AccordionSection
import dev.keel.foundation.sdui.home.ArticleCarouselSection
import dev.keel.foundation.designsystem.component.KeelSearchPrompt
import dev.keel.foundation.designsystem.component.KeelNoticeList
import dev.keel.foundation.sdui.home.NoticeListSection
import dev.keel.foundation.designsystem.component.KeelNoticeStrip
import dev.keel.foundation.designsystem.component.KeelTileApps
import dev.keel.foundation.designsystem.motion.keelSharedBounds
import dev.keel.foundation.sdui.home.NoticeStripSection
import dev.keel.foundation.sdui.home.SlotSection
import dev.keel.foundation.sdui.home.SearchPromptSection
import dev.keel.foundation.sdui.home.ChipGroupSection
import dev.keel.foundation.sdui.home.ContactCardSection
import dev.keel.foundation.sdui.home.PeopleListSection
import dev.keel.foundation.sdui.home.ResourceListSection
import dev.keel.foundation.sdui.home.TileGridSection
import dev.keel.foundation.sdui.home.HighlightSection
import dev.keel.foundation.sdui.home.NextLinkSection
import dev.keel.foundation.sdui.home.NumberedListSection
import dev.keel.foundation.sdui.home.TopicCardSection
import dev.keel.foundation.sdui.home.BannerCarouselSection
import dev.keel.foundation.sdui.home.CampaignBannerSection
import dev.keel.foundation.sdui.home.CardListSection
import dev.keel.foundation.sdui.home.OptionGroupSection
import dev.keel.foundation.designsystem.component.KeelOptionGroup
import dev.keel.foundation.sdui.home.ChipRowSection
import dev.keel.foundation.sdui.home.BaseSection
import dev.keel.foundation.sdui.home.HomeSection
import dev.keel.foundation.sdui.home.SectionKinds
import dev.keel.foundation.sdui.home.InfoRowSection
import dev.keel.foundation.sdui.home.RichTextSection
import dev.keel.foundation.sdui.home.SectionTab
import dev.keel.foundation.sdui.home.StoreCarouselSection
import dev.keel.foundation.sdui.home.TabsSection

/**
 * Adds the server's sections to a LazyColumn. Each section is an item with a stable key
 * and its contentType, so that Compose recycles well when scrolling.
 * [itemModifier] wraps each section (e.g. an opaque background to cover a hero sitting behind).
 * [onAction] receives the opaque action of the tapped element; the screen decides what to do.
 *
 * Tabs ([TabsSection]): the chip row is one item and the sections of the active tab are added
 * as items of their own (they are still lazy). [selectedTabs] (section id → tab id) is kept by the
 * screen; if missing, the first tab is used. [onSelectTab] reports when the user changes. [animatePlacement] set to
 * false: the sections settle without a spring (the hub, where what moves them is the hero's height).
 */
fun LazyListScope.homeSections(
    sections: List<HomeSection>,
    onAction: (String) -> Unit,
    itemModifier: Modifier = Modifier,
    selectedTabs: Map<String, String> = emptyMap(),
    onSelectTab: (sectionId: String, tabId: String) -> Unit = { _, _ -> },
    animatePlacement: Boolean = true,
) {
    sections.forEachIndexed { position, section ->
        if (section is RichTextSection) {
            // One item per block: a text can have a hundred paragraphs and this way it stays lazy.
            section.blocks.forEachIndexed { index, block ->
                item(key = "sdui:${section.id}:$index", contentType = "rich:${block.kind}") {
                    KeelRichBlock(block, Modifier.animateItem())
                }
            }
            return@forEachIndexed
        }
        item(key = "sdui:${section.id}", contentType = section.contentType) {
            // It enters staggered the first time (appearIn, which already fades: animateItem only rearranges) and respects the motion
            // level. The reading text (RichText, above) is not animated.
            val motion = KeelTheme.motion
            Box(
                Modifier
                    .animateItem(fadeInSpec = null, fadeOutSpec = null, placementSpec = if (motion.animates && animatePlacement) motion.gentle() else null)
                    // Large blocks of rows arrive with their frame and their rows enter one after another (inside);
                    // if they entered whole they would leave a white gap the size of the block.
                    .then(if (section.cascadesInside) Modifier else Modifier.appearIn(position))
                    .then(itemModifier)
                    // For the walkthrough and the what's-new items (config/whats-new.json, "anchor": "section:{id}").
                    .tipAnchor("section:${section.id}"),
            ) {
                if (section is TabsSection) {
                    TabChips(section, section.selected(selectedTabs).id, onSelect = { onSelectTab(section.id, it) })
                } else {
                    SectionView(section, onAction)
                }
            }
        }
        if (section is TabsSection) {
            homeSections(section.selected(selectedTabs).sections, onAction, itemModifier, selectedTabs, onSelectTab, animatePlacement)
        }
    }
}

/**
 * Large screens: the same sections as
 * [homeSections] split into two columns, in the same order. On the left (wider) goes the first part, which is what
 * you come to do and what has a date; on the right, the rest. «¿Buscas algo más?» does not go: the search is already in the bar.
 * It is not lazy: a cover has few sections.
 */
fun LazyListScope.homeSectionsInColumns(
    sections: List<HomeSection>,
    onAction: (String) -> Unit,
    modifier: Modifier = Modifier,
    selectedTabs: Map<String, String> = emptyMap(),
    onSelectTab: (sectionId: String, tabId: String) -> Unit = { _, _ -> },
) {
    val shown = sections.filterNot { it is SearchPromptSection || (it is NextLinkSection && it.link.layout == CLOSING) }
    if (shown.isEmpty()) return
    val (left, right) = splitForColumns(shown)
    item(key = "sdui:columnas", contentType = "columns") {
        androidx.compose.foundation.layout.Row(
            modifier,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(dev.keel.foundation.designsystem.theme.Spacing.l),
        ) {
            SectionColumn(left, onAction, selectedTabs, onSelectTab, Modifier.weight(LEFT_WEIGHT))
            if (right.isNotEmpty()) SectionColumn(right, onAction, selectedTabs, onSelectTab, Modifier.weight(1f))
        }
    }
}

/** The closing «¿Buscas algo más? · Ver todo» (`next_link` with `layout: closing`). */
private const val CLOSING = "closing"

/** The left column is a bit wider. */
private const val LEFT_WEIGHT = 1.5f

/**
 * Splits in order: the left keeps the first part until it carries more than half the weight. A long text or a list
 * weighs more than a row of cards, so that the two columns end up similar.
 */
internal fun splitForColumns(sections: List<HomeSection>): Pair<List<HomeSection>, List<HomeSection>> {
    if (sections.size < 2) return sections to emptyList()
    val weights = sections.map { it.columnWeight }
    val total = weights.sum()
    var acc = 0
    var cut = 0
    while (cut < sections.size - 1 && acc + weights[cut] <= total * LEFT_SHARE) {
        acc += weights[cut]
        cut++
    }
    if (cut == 0) cut = 1
    return sections.take(cut) to sections.drop(cut)
}

private const val LEFT_SHARE = 0.6

/** How much a section takes up, roughly, to split the columns. */
private val HomeSection.columnWeight: Int
    get() = SectionKinds.of(this)?.columnWeight ?: when (this) {
        is OptionGroupSection, is NoticeListSection, is TabsSection -> 3
        is RichTextSection, is AccordionSection, is NumberedListSection -> 3
        is ChipRowSection, is InfoRowSection, is NoticeStripSection -> 1
        else -> 2
    }

/** A column of sections, one below another, with the tabs resolved in place. */
@androidx.compose.runtime.Composable
private fun SectionColumn(
    sections: List<HomeSection>,
    onAction: (String) -> Unit,
    selectedTabs: Map<String, String>,
    onSelectTab: (sectionId: String, tabId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.layout.Column(
        modifier,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(dev.keel.foundation.designsystem.theme.Spacing.m),
    ) {
        sections.forEachIndexed { position, section ->
            Box(Modifier.appearIn(position).tipAnchor("section:${section.id}")) {
                when (section) {
                    is TabsSection -> androidx.compose.foundation.layout.Column(
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(dev.keel.foundation.designsystem.theme.Spacing.m),
                    ) {
                        TabChips(section, section.selected(selectedTabs).id, onSelect = { onSelectTab(section.id, it) })
                        SectionColumn(section.selected(selectedTabs).sections, onAction, selectedTabs, onSelectTab)
                    }
                    is RichTextSection -> androidx.compose.foundation.layout.Column {
                        section.blocks.forEach { block -> KeelRichBlock(block) }
                    }
                    else -> SectionView(section, onAction)
                }
            }
        }
    }
}

/** Large sections whose rows enter one after another on their own (`KeelOptionGroup`). */
private val HomeSection.cascadesInside: Boolean
    get() = this is OptionGroupSection || SectionKinds.of(this)?.cascadesInside == true

private fun TabsSection.selected(selectedTabs: Map<String, String>): SectionTab =
    tabs.firstOrNull { it.id == selectedTabs[id] } ?: tabs.first()

private val HomeSection.contentType: String
    get() = if (this !is BaseSection) SectionKinds.of(this)?.name ?: "unknown" else when (this) {
        is ChipRowSection -> "chip_row"
        is InfoRowSection -> "info_row"
        is StoreCarouselSection -> "store_carousel"
        is BannerCarouselSection -> "banner_carousel"
        is CampaignBannerSection -> "campaign_banner"
        is LiveCardSection -> "live_card"
        is StreamListSection -> "stream_list"
        is CardListSection -> "card_list"
        is ShortcutCardsSection -> "shortcut_cards"
        is TabsSection -> "tabs"
        is ArticleCarouselSection -> "article_carousel"
        is NoticeStripSection -> "notice_strip"
        is NoticeListSection -> "notice_list"
        is SearchPromptSection -> "search_prompt"
        is SlotSection -> "slot"
        is RichTextSection -> "rich_text"
        is TopicCardSection -> "topic_card"
        is NumberedListSection -> "numbered_list"
        is AccordionSection -> "accordion"
        is ChipGroupSection -> "chip_group"
        is HighlightSection -> "highlight"
        is NextLinkSection -> "next_link"
        is PeopleListSection -> "people_list"
        is ContactCardSection -> "contact_card"
        is ResourceListSection -> "resource_list"
        is TileGridSection -> "tile_grid"
        is OptionGroupSection -> "option_group"
    }

private val CarouselPadding = PaddingValues(horizontal = Spacing.m)

/**
 * A section as the person sees it: if it is a base type the project dresses its own way ([SectionStyle]), in that way
 * (with [HomeSectionView] at hand for whatever does not change); if not, [HomeSectionView].
 */
@Composable
internal fun SectionView(section: HomeSection, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    val style = (section as? BaseSection)?.let { SectionKinds.styleOf(it) }
    if (style != null) {
        style.Content(section as BaseSection, onAction, modifier) { HomeSectionView(section, onAction, it) }
    } else {
        HomeSectionView(section, onAction, modifier)
    }
}

/**
 * A standalone view of a section (outside a LazyColumn). Tabs keep their selection right here.
 *
 * If it takes the place of its skeleton (the information just arrived), its pieces fill it in order: the title and then
 * each card of the list or carousel ([rememberArrivalAfterSkeleton]). With the information already saved it arrives
 * complete, all at once, with its section.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeSectionView(section: HomeSection, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    fun act(action: String?) = { action?.let(onAction); Unit }
    val arrival = rememberArrivalAfterSkeleton()
    fun step(index: Int) = Modifier.arrive(arrival, index)

    if (section !is BaseSection) {
        // A type of the project's own: it draws itself (SectionKind). One the app does not know takes up no space.
        SectionKinds.of(section)?.Content(section, onAction, modifier)
        return
    }
    when (section) {
        is ChipRowSection -> Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            section.header?.let { KeelSectionTitle(it, onClick = act(it.action), modifier = step(0)) }
            if (section.wrap) {
                FlowRow(
                    modifier = Modifier.padding(horizontal = Spacing.m),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                    // No extra spacing: each chip already reserves the minimum touch area (48dp) above and below.
                ) {
                    section.items.forEachIndexed { i, chip -> KeelChip(chip, onClick = act(chip.action), modifier = step(1 + i), compact = true) }
                }
            } else {
                LazyRow(contentPadding = CarouselPadding, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    itemsIndexed(section.items) { i, chip -> KeelChip(chip, onClick = act(chip.action), modifier = step(1 + i)) }
                }
            }
        }

        is ArticleCarouselSection -> Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            section.header?.let { KeelSectionTitle(it, onClick = act(it.action), modifier = step(0)) }
            LazyRow(contentPadding = CarouselPadding, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                itemsIndexed(section.items, key = { _, it -> it.id }) { i, article ->
                    if (section.layout == "share") {
                        dev.keel.foundation.designsystem.component.KeelShareCard(article, onClick = act(article.action), modifier = step(1 + i).keelSharedBounds(article.action).lockedBy(article.action))
                    } else {
                        KeelArticleCard(article, onClick = act(article.action), modifier = step(1 + i).keelSharedBounds(article.action).lockedBy(article.action))
                    }
                }
            }
        }

        is RichTextSection -> Column(modifier) { section.blocks.forEach { KeelRichBlock(it) } }

        is TopicCardSection -> KeelTopicCard(section.card, onAction, modifier.padding(horizontal = Spacing.m))

        is NumberedListSection -> Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            section.header?.let { KeelSectionTitle(it, onClick = act(it.action), modifier = step(0)) }
            section.items.forEachIndexed { i, item ->
                KeelNumberedCard(item, onAction, Modifier.padding(horizontal = Spacing.m).then(step(1 + i)))
            }
        }

        is AccordionSection -> Column(
            modifier.padding(horizontal = Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            section.items.forEachIndexed { index, item -> KeelAccordion(item, key = "${section.id}:$index") }
        }

        is ChipGroupSection -> Column(
            modifier.padding(horizontal = Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            section.groups.forEach { KeelChipGroup(it, onAction) }
        }

        is HighlightSection -> KeelHighlight(section.highlight, modifier.padding(horizontal = Spacing.m))

        is NextLinkSection -> KeelNextLink(section.link, onAction, modifier.padding(horizontal = Spacing.m))

        is PeopleListSection -> Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            section.header?.let { KeelSectionTitle(it, onClick = act(it.action), modifier = step(0)) }
            KeelPeopleList(section.people, onAction, Modifier.padding(horizontal = Spacing.m))
        }

        is ContactCardSection -> KeelContactCard(section.card, onAction, modifier.padding(horizontal = Spacing.m))

        is ResourceListSection -> Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            section.header?.let { KeelSectionTitle(it, onClick = act(it.action), modifier = step(0)) }
            section.items.forEachIndexed { i, row -> KeelResourceRow(row, onAction, Modifier.padding(horizontal = Spacing.m).then(step(1 + i))) }
        }

        is TileGridSection -> Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            section.header?.let { KeelSectionTitle(it, onClick = act(it.action), modifier = step(0)) }
            when (section.layout) {
                TileLayout.Grid -> KeelTileGrid(section.tiles, onAction, Modifier.padding(horizontal = Spacing.m))
                TileLayout.Carousel -> KeelTileCarousel(section.tiles, onAction)
                TileLayout.Circles -> KeelTileCircles(section.tiles, onAction)
                TileLayout.Apps -> KeelTileApps(section.tiles, onAction, Modifier.padding(horizontal = Spacing.m))
            }
        }

        is NoticeStripSection -> KeelNoticeStrip(
            section.strip,
            onClick = act(section.strip.action),
            onDismiss = section.strip.dismissAction?.let { act(it) },
            modifier = modifier.padding(horizontal = Spacing.m).keelSharedBounds(section.strip.action).lockedBy(section.strip.action),
        )

        is NoticeListSection -> Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            section.header?.let { KeelSectionTitle(it, onClick = act(it.action), modifier = step(0)) }
            // The notices, in a carousel of cards.
            LazyRow(contentPadding = CarouselPadding, horizontalArrangement = Arrangement.spacedBy(Spacing.s + 2.dp)) {
                itemsIndexed(section.items) { i, notice ->
                    dev.keel.foundation.designsystem.component.KeelNoticeCard(notice, onClick = act(notice.action), modifier = step(1 + i).keelSharedBounds(notice.action).lockedBy(notice.action))
                }
            }
        }

        is SearchPromptSection -> KeelSearchPrompt(
            section.prompt,
            onClick = act(section.prompt.action),
            // Tests touch it by its section id (`section.{id}`).
            modifier = modifier.padding(horizontal = Spacing.m).lockedBy(section.prompt.action).testTag("section.${section.id}"),
        )

        // The app replaces it before drawing (foundation:dashboard); if one were left, it takes up no space.
        is SlotSection -> Unit

        is InfoRowSection -> KeelInfoRow(section.row, onClick = act(section.row.action), modifier = modifier.lockedBy(section.row.action))

        is StoreCarouselSection -> Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            KeelSectionTitle(section.header, onClick = act(section.header.action), modifier = step(0))
            LazyRow(contentPadding = CarouselPadding, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                itemsIndexed(section.items) { i, store -> KeelStoreCard(store, onClick = act(store.action), modifier = step(1 + i).lockedBy(store.action)) }
            }
        }

        is BannerCarouselSection -> Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            section.header?.let { KeelSectionTitle(it, onClick = act(it.action), modifier = step(0)) }
            LazyRow(contentPadding = CarouselPadding, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                itemsIndexed(section.items) { i, banner -> KeelPromoBanner(banner, onClick = act(banner.action), modifier = step(1 + i).lockedBy(banner.action)) }
            }
        }

        is CampaignBannerSection -> KeelCampaignBanner(
            section.banner,
            onClick = act(section.banner.action),
            modifier = modifier.padding(horizontal = Spacing.m).lockedBy(section.banner.action),
        )

        is StreamListSection -> Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            section.header?.let { KeelSectionTitle(it, onClick = act(it.action), modifier = step(0)) }
            StreamItems(section, onAction)
        }

        is LiveCardSection -> Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            section.header?.let { KeelSectionTitle(it, onClick = act(it.action), modifier = step(0)) }
            KeelLiveCard(section.card, onClick = act(section.card.action), modifier = Modifier.padding(horizontal = Spacing.m).popIn(0).keelSharedBounds(section.card.action).lockedBy(section.card.action))
        }

        is ShortcutCardsSection -> Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            section.header?.let { KeelSectionTitle(it, onClick = act(it.action), modifier = step(0)) }
            KeelShortcutCards(section.items, onAction, Modifier.padding(horizontal = Spacing.m), lead = section.lead)
        }

        is OptionGroupSection -> KeelOptionGroup(
            title = section.title,
            items = section.items,
            onClick = { item -> item.action?.let(onAction) },
            modifier = modifier,
            layout = section.layout,
            footer = section.footer,
        )
        is CardListSection -> Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            section.header?.let { KeelSectionTitle(it, onClick = act(it.action), modifier = step(0)) }
            section.items.forEachIndexed { i, card ->
                KeelCard(
                    model = card,
                    onClick = card.action?.let { action -> { onAction(action) } },
                    modifier = Modifier.padding(horizontal = Spacing.m).then(step(1 + i)).keelSharedBounds(card.action).lockedBy(card.action),
                )
            }
        }

        is TabsSection -> {
            var selectedId by rememberSaveable(section.id) { mutableStateOf(section.tabs.first().id) }
            val tab = section.selected(mapOf(section.id to selectedId))
            Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                TabChips(section, tab.id, onSelect = { selectedId = it })
                tab.sections.forEach { SectionView(it, onAction) }
            }
        }
    }
}

/** The broadcasts of a [StreamListSection]: in a list, or side by side with `layout: carousel`. */
@Composable
private fun StreamItems(section: StreamListSection, onAction: (String) -> Unit) {
    if (section.layout == StreamListSection.LAYOUT_CAROUSEL) {
        KeelStreamCarousel(section.items, onAction, contentPadding = CarouselPadding)
    } else {
        KeelStreamList(section.items, onAction, Modifier.padding(horizontal = Spacing.m))
    }
}

/** Chip row of a [TabsSection]; it marks the active one. */
@Composable
private fun TabChips(section: TabsSection, selectedId: String, onSelect: (String) -> Unit) {
    LazyRow(contentPadding = CarouselPadding, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        items(section.tabs, key = { it.id }) { tab ->
            KeelChip(
                model = ChipModel(id = tab.id, label = tab.label, leading = tab.leading, selected = tab.id == selectedId),
                onClick = { onSelect(tab.id) },
            )
        }
    }
}
