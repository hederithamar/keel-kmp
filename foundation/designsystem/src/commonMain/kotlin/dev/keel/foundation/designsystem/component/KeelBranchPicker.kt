package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.model.ChipModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/** A branch in the picker: its id, its display name and its organization. */
data class BranchOption(val id: String, val name: String, val organization: String? = null)

/**
 * Choose another branch from the directory: the field to search by name or place; organizations as a filter ("All"
 * and one per organization), not as a required step; and the branches in a card, one row per branch with its
 * organization. Used by whoever acts on branches that are not their own: whoever can everywhere or in their
 * organizations. The search is done by whoever uses it (`BranchPick` in `foundation:domain`); this only draws it.
 *
 * [organizationName] gives an organization's name by its id (without it, the id is shown). [onSurface]: inside a white
 * card or sheet.
 */
@Composable
fun KeelBranchPicker(
    organizations: List<String>,
    organization: String?,
    query: String,
    results: List<BranchOption>,
    onOrganization: (String?) -> Unit,
    onQuery: (String) -> Unit,
    onPick: (BranchOption) -> Unit,
    modifier: Modifier = Modifier,
    onSurface: Boolean = true,
    organizationName: (String) -> String = { it },
) {
    val colors = KeelTheme.colors
    Column(modifier.testTag("branch.search"), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        KeelSearchField(value = query, onValueChange = onQuery, placeholder = Texts.Design.Branches.placeholder, onSurface = onSurface)
        if (organizations.size > 1) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                item { KeelChip(ChipModel("all", Texts.Design.Branches.all, selected = organization == null), onClick = { onOrganization(null) }) }
                items(organizations) { id ->
                    KeelChip(ChipModel("org:$id", organizationName(id), selected = organization == id), onClick = { onOrganization(id) })
                }
            }
        }
        if (results.isEmpty()) {
            Text(
                if (organization != null && organizations.size > 1) Texts.Design.Branches.emptyTryAll else Texts.Design.Branches.empty,
                style = KeelTheme.typography.bodySmall,
                color = colors.textSecondary.color,
            )
        } else {
            // On a white sheet or card, the results card is told apart by a border.
            KeelPanel(outlined = onSurface) {
                results.forEachIndexed { i, branch ->
                    if (i > 0) KeelDivider()
                    KeelListRow(
                        title = branch.name,
                        subtitle = branch.organization?.let(organizationName),
                        showChevron = true,
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier.testTag("branch.option"),
                        onClick = { onPick(branch) },
                    )
                }
            }
        }
    }
}
