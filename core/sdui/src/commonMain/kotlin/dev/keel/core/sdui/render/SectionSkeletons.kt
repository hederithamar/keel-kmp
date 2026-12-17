package dev.keel.core.sdui.render

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.keel.core.designsystem.component.KeelBannerCarouselSkeleton
import dev.keel.core.designsystem.component.KeelCampaignBannerSkeleton
import dev.keel.core.designsystem.component.KeelCardListSkeleton
import dev.keel.core.designsystem.component.KeelShortcutCardsSkeleton
import dev.keel.core.sdui.home.ShortcutCardsSection
import dev.keel.core.sdui.home.LiveCardSection
import dev.keel.core.sdui.home.StreamListSection
import androidx.compose.foundation.layout.padding
import dev.keel.core.designsystem.theme.Spacing
import dev.keel.core.designsystem.component.KeelChipRowSkeleton
import dev.keel.core.designsystem.component.KeelInfoRowSkeleton
import dev.keel.core.designsystem.component.KeelStoreCarouselSkeleton
import dev.keel.core.sdui.home.AccordionSection
import dev.keel.core.sdui.home.ArticleCarouselSection
import dev.keel.core.sdui.home.SearchPromptSection
import dev.keel.core.sdui.home.SlotSection
import dev.keel.core.sdui.home.NoticeListSection
import dev.keel.core.sdui.home.NoticeStripSection
import dev.keel.core.sdui.home.ChipGroupSection
import dev.keel.core.sdui.home.ContactCardSection
import dev.keel.core.sdui.home.PeopleListSection
import dev.keel.core.sdui.home.ResourceListSection
import dev.keel.core.sdui.home.TileGridSection
import dev.keel.core.sdui.home.HighlightSection
import dev.keel.core.sdui.home.NextLinkSection
import dev.keel.core.sdui.home.NumberedListSection
import dev.keel.core.sdui.home.TopicCardSection
import dev.keel.core.sdui.home.BannerCarouselSection
import dev.keel.core.sdui.home.CampaignBannerSection
import dev.keel.core.sdui.home.CardListSection
import dev.keel.core.sdui.home.OptionGroupSection
import dev.keel.core.sdui.home.ChipRowSection
import dev.keel.core.sdui.home.HomeSection
import dev.keel.core.sdui.home.InfoRowSection
import dev.keel.core.sdui.home.RichTextSection
import dev.keel.core.sdui.home.StoreCarouselSection
import dev.keel.core.sdui.home.TabsSection

/**
 * Skeletons shaped like [sections] (normally those of the screen's bundled layout), so that what
 * shows while loading matches what arrives. Tabs show their chips and the first tab.
 * Without sections, a generic shape (chips + cards).
 * The items use animateItem: when the real content arrives they are replaced with a fade.
 */
fun LazyListScope.sectionSkeletons(sections: List<HomeSection>, itemModifier: Modifier = Modifier) {
    if (sections.isEmpty()) {
        skeletonItem("default-chips", itemModifier) { KeelChipRowSkeleton() }
        skeletonItem("default-cards", itemModifier) { KeelCardListSkeleton() }
    } else {
        addSkeletons(sections, itemModifier)
    }
}

private fun LazyListScope.addSkeletons(sections: List<HomeSection>, itemModifier: Modifier) {
    sections.forEach { section ->
        skeletonItem(section.id, itemModifier) { SectionSkeleton(section) }
        if (section is TabsSection) addSkeletons(section.tabs.first().sections, itemModifier)
    }
}

/** A new section type adds its skeleton here (the `when` does not compile without it). */
@Composable
fun SectionSkeleton(section: HomeSection, modifier: Modifier = Modifier) {
    when (section) {
        is ChipRowSection, is TabsSection -> KeelChipRowSkeleton(modifier)
        is ArticleCarouselSection -> KeelStoreCarouselSkeleton(modifier)
        is SlotSection -> Unit
        is NoticeStripSection -> KeelInfoRowSkeleton(modifier)
        is NoticeListSection -> KeelCardListSkeleton(modifier)
        is SearchPromptSection -> KeelCampaignBannerSkeleton(modifier)
        is RichTextSection, is AccordionSection, is NumberedListSection ->
            KeelCardListSkeleton(modifier, count = 3, showHeader = false)
        is TopicCardSection, is HighlightSection -> KeelCampaignBannerSkeleton(modifier)
        is ChipGroupSection -> KeelChipRowSkeleton(modifier)
        is NextLinkSection -> KeelInfoRowSkeleton(modifier)
        is PeopleListSection, is ResourceListSection -> KeelCardListSkeleton(modifier, count = 3, showHeader = true)
        is ContactCardSection -> KeelCampaignBannerSkeleton(modifier)
        is TileGridSection -> KeelCardListSkeleton(modifier, count = 2, showHeader = true)
        is OptionGroupSection -> KeelCardListSkeleton(modifier, count = section.items.size.coerceIn(1, 4), showHeader = section.title != null)
        is InfoRowSection -> KeelInfoRowSkeleton(modifier)
        is StoreCarouselSection -> KeelStoreCarouselSkeleton(modifier)
        is BannerCarouselSection -> KeelBannerCarouselSkeleton(modifier)
        is CampaignBannerSection -> KeelCampaignBannerSkeleton(modifier)
        is LiveCardSection -> KeelInfoRowSkeleton(modifier.padding(horizontal = Spacing.m))
        is StreamListSection -> KeelCardListSkeleton(modifier, count = section.items.size.coerceIn(1, 5), showHeader = section.header != null)
        is ShortcutCardsSection -> KeelShortcutCardsSkeleton(modifier, count = section.items.size.coerceIn(1, 4), showHeader = section.header != null)
        is CardListSection -> KeelCardListSkeleton(
            modifier,
            count = section.items.size.coerceIn(1, 6),
            showHeader = section.header != null,
        )
    }
}

private fun LazyListScope.skeletonItem(id: String, modifier: Modifier, content: @Composable () -> Unit) {
    item(key = "skeleton:$id", contentType = "skeleton") {
        Box(Modifier.animateItem().then(modifier)) { content() }
    }
}
