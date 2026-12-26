package dev.keel.foundation.designsystem.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import dev.keel.foundation.designsystem.component.KeelButton
import dev.keel.foundation.designsystem.component.KeelCard
import dev.keel.foundation.designsystem.component.KeelChip
import dev.keel.foundation.designsystem.component.KeelDivider
import dev.keel.foundation.designsystem.component.KeelEyebrow
import dev.keel.foundation.designsystem.component.KeelHubMorphBar
import dev.keel.foundation.designsystem.component.KeelIcons
import dev.keel.foundation.designsystem.component.KeelListRow
import dev.keel.foundation.designsystem.component.KeelListSkeleton
import dev.keel.foundation.designsystem.component.KeelPanel
import dev.keel.foundation.designsystem.component.KeelProgressTrack
import dev.keel.foundation.designsystem.component.KeelSearchField
import dev.keel.foundation.designsystem.component.KeelSectionHeader
import dev.keel.foundation.designsystem.component.KeelSegments
import dev.keel.foundation.designsystem.component.KeelShortcutCards
import dev.keel.foundation.designsystem.component.KeelStepProgress
import dev.keel.foundation.designsystem.component.KeelTextField
import dev.keel.foundation.designsystem.component.KeelTileApps
import dev.keel.foundation.designsystem.component.KeelTopBar
import dev.keel.foundation.designsystem.component.LocalSectionLocks
import dev.keel.foundation.designsystem.component.StepProgressStyle
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.model.ButtonStyle
import dev.keel.foundation.designsystem.model.CardModel
import dev.keel.foundation.designsystem.model.ChipModel
import dev.keel.foundation.designsystem.model.HubNavItemModel
import dev.keel.foundation.designsystem.model.SectionHeaderModel
import dev.keel.foundation.designsystem.model.ShortcutCardModel
import dev.keel.foundation.designsystem.model.TextFieldModel
import dev.keel.foundation.designsystem.model.TileModel
import dev.keel.foundation.designsystem.model.TopBarModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.model.SectionLock
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * A design system sample: a stable [id] (it names its snapshot), a [group] to file it under in the catalog, and
 * [content], which draws it with example data.
 */
class CatalogEntry(val id: String, val group: String, val title: String, val content: @Composable () -> Unit)

/**
 * The catalog: a single list that feeds the previews (CatalogPreviews.kt), the snapshot tests
 * (CatalogSnapshotTest) and the screen that shows it in a test build ([KeelCatalogScreen]).
 *
 * **When you create or change a component, add or adjust its sample here** and record its snapshot again
 * (`KEEL_SNAPSHOTS_RECORD=1 ./gradlew :foundation:designsystem:jvmTest --tests "*CatalogSnapshotTest*"`). The texts are
 * examples and are not translated: only whoever develops sees them.
 */
val KeelCatalog: List<CatalogEntry> = listOf(
    CatalogEntry("buttons", "Actions", "KeelButton") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            KeelButton(ButtonModel("Save"), onClick = {})
            KeelButton(ButtonModel("Not now", style = ButtonStyle.Secondary), onClick = {})
            KeelButton(ButtonModel("See more", style = ButtonStyle.Text), onClick = {})
            KeelButton(ButtonModel("Unavailable", enabled = false), onClick = {})
        }
    },
    CatalogEntry("chips", "Actions", "KeelChip and KeelSegments") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                KeelChip(ChipModel("a", "All", selected = true), onClick = {})
                KeelChip(ChipModel("b", "Downtown"), onClick = {})
                KeelChip(ChipModel("c", "Read only"), onClick = null)
            }
            KeelSegments(options = listOf("Day", "Week", "Month"), selected = 1, onSelect = {})
        }
    },
    CatalogEntry("fields", "Inputs", "KeelTextField") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            KeelTextField(TextFieldModel("Name", "Ann Carter"), onValueChange = {})
            KeelTextField(TextFieldModel("Email", "ann@", error = "Enter a complete email"), onValueChange = {})
        }
    },
    CatalogEntry("search", "Inputs", "KeelSearchField") {
        KeelSearchField(value = "", onValueChange = {}, placeholder = "What are you looking for?", onSurface = true)
    },
    CatalogEntry("card", "Content", "KeelCard") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            KeelCard(CardModel("Downtown branch", subtitle = "120 Main St.", leading = "🏢", showChevron = true), onClick = {})
            KeelCard(CardModel("No detail"))
        }
    },
    CatalogEntry("rows", "Content", "KeelPanel, KeelListRow and KeelDivider") {
        KeelPanel(modifier = Modifier.fillMaxWidth()) {
            KeelListRow(title = "Language", subtitle = "Same as my phone", icon = KeelIcons.Lock, showChevron = true, onClick = {})
            KeelDivider(inset = Spacing.m)
            KeelListRow(title = "Appearance", showChevron = true, onClick = {})
        }
    },
    CatalogEntry("headers", "Content", "KeelEyebrow and KeelSectionHeader") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            KeelEyebrow("Your account")
            KeelSectionHeader(SectionHeaderModel("My roles", subtitle = "What you can do in each place."))
        }
    },
    CatalogEntry("progress", "State", "KeelProgressTrack and KeelStepProgress") {
        val colors = KeelTheme.colors
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            KeelProgressTrack(fraction = 0.6f, color = colors.actionPrimary.color, track = colors.border.color, modifier = Modifier.fillMaxWidth())
            KeelStepProgress(total = 4, current = 1)
            KeelStepProgress(total = 4, current = 2, style = StepProgressStyle.Bar, modifier = Modifier.fillMaxWidth())
        }
    },
    CatalogEntry("top-bar", "Structure", "KeelTopBar") {
        KeelTopBar(TopBarModel("Saved", showBack = true))
    },
    CatalogEntry("locks", "State", "What is locked: KeelHubMorphBar, KeelTileApps and KeelShortcutCards") {
        val locks = remember { MutableStateFlow(listOf("catalog", "club").associateWith { SectionLock(it, it, "") }) }
        CompositionLocalProvider(LocalSectionLocks provides locks) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                // At the top and shrunk by the scroll.
                listOf(0f, 1f).forEach { progress ->
                    KeelHubMorphBar(
                        title = "Downtown", items = Destinations, selectedId = "home", userName = "Ann", onTitleClick = null, onSelect = {},
                        onProfileClick = {}, progress = { progress }, overMedia = 0f,
                    )
                }
                KeelTileApps(
                    listOf(TileModel(title = "Shop", icon = "gift", action = "shop"), TileModel(title = "Catalog", icon = "bookmark", action = "catalog")),
                    onAction = {},
                )
                KeelShortcutCards(
                    listOf(
                        ShortcutCardModel(title = "Shop", icon = "gift", action = "shop", hint = "Nothing yet"),
                        ShortcutCardModel(title = "Catalog", icon = "bookmark", action = "catalog", hint = "Nothing yet"),
                    ),
                    onAction = {},
                )
            }
        }
    },
    CatalogEntry("skeleton", "State", "KeelListSkeleton") {
        KeelListSkeleton(count = 2)
    },
)

/** Home's five destinations, for the "locks" sample. */
private val Destinations = listOf("Home", "Shop", "Help", "Catalog").map { HubNavItemModel(id = it.lowercase(), title = it, action = it.lowercase()) } +
    HubNavItemModel(id = "club", title = "Club", icon = "bookmark", action = "club", dock = true)
