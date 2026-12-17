package dev.keel.core.designsystem.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.keel.core.designsystem.component.KeelButton
import dev.keel.core.designsystem.component.KeelCard
import dev.keel.core.designsystem.component.KeelChip
import dev.keel.core.designsystem.component.KeelDivider
import dev.keel.core.designsystem.component.KeelEyebrow
import dev.keel.core.designsystem.component.KeelIcons
import dev.keel.core.designsystem.component.KeelListRow
import dev.keel.core.designsystem.component.KeelListSkeleton
import dev.keel.core.designsystem.component.KeelPanel
import dev.keel.core.designsystem.component.KeelProgressTrack
import dev.keel.core.designsystem.component.KeelSearchField
import dev.keel.core.designsystem.component.KeelSectionHeader
import dev.keel.core.designsystem.component.KeelSegments
import dev.keel.core.designsystem.component.KeelStepProgress
import dev.keel.core.designsystem.component.KeelTextField
import dev.keel.core.designsystem.component.KeelTopBar
import dev.keel.core.designsystem.component.StepProgressStyle
import dev.keel.core.designsystem.model.ButtonModel
import dev.keel.core.designsystem.model.ButtonStyle
import dev.keel.core.designsystem.model.CardModel
import dev.keel.core.designsystem.model.ChipModel
import dev.keel.core.designsystem.model.SectionHeaderModel
import dev.keel.core.designsystem.model.TextFieldModel
import dev.keel.core.designsystem.model.TopBarModel
import dev.keel.core.designsystem.theme.KeelTheme
import dev.keel.core.designsystem.theme.Spacing
import dev.keel.core.designsystem.theme.color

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
 * (`KEEL_SNAPSHOTS_RECORD=1 ./gradlew :core:designsystem:jvmTest --tests "*CatalogSnapshotTest*"`). The texts are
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
    CatalogEntry("skeleton", "State", "KeelListSkeleton") {
        KeelListSkeleton(count = 2)
    },
)
