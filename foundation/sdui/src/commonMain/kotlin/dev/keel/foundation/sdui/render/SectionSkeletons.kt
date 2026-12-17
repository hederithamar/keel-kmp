package dev.keel.foundation.sdui.render

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.keel.foundation.designsystem.component.KeelBannerCarouselSkeleton
import dev.keel.foundation.designsystem.component.KeelCampaignBannerSkeleton
import dev.keel.foundation.designsystem.component.KeelCardListSkeleton
import dev.keel.foundation.designsystem.component.KeelShortcutCardsSkeleton
import dev.keel.foundation.sdui.home.ShortcutCardsSection
import dev.keel.foundation.sdui.home.LiveCardSection
import dev.keel.foundation.sdui.home.StreamListSection
import androidx.compose.foundation.layout.padding
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.component.KeelChipRowSkeleton
import dev.keel.foundation.designsystem.component.KeelInfoRowSkeleton
import dev.keel.foundation.designsystem.component.KeelStoreCarouselSkeleton
import dev.keel.foundation.sdui.home.AccordionSection
import dev.keel.foundation.sdui.home.ArticleCarouselSection
import dev.keel.foundation.sdui.home.SearchPromptSection
import dev.keel.foundation.sdui.home.SlotSection
import dev.keel.foundation.sdui.home.NoticeListSection
import dev.keel.foundation.sdui.home.NoticeStripSection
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
import dev.keel.foundation.sdui.home.ChipRowSection
import dev.keel.foundation.sdui.home.BaseSection
import dev.keel.foundation.sdui.home.HomeSection
import dev.keel.foundation.sdui.home.SectionKinds
import dev.keel.foundation.sdui.home.InfoRowSection
import dev.keel.foundation.sdui.home.RichTextSection
import dev.keel.foundation.sdui.home.StoreCarouselSection
import dev.keel.foundation.sdui.home.TabsSection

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

/**
 * A new base type adds its skeleton here (the `when` does not compile without it); a project type brings its own
 * ([dev.keel.foundation.sdui.home.SectionKind.Skeleton]).
 */
@Composable
fun SectionSkeleton(section: HomeSection, modifier: Modifier = Modifier) {
    if (section !is BaseSection) {
        SectionKinds.of(section)?.Skeleton(section, modifier)
        return
    }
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
