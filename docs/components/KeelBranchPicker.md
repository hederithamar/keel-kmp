# KeelBranchPicker

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelBranchPicker.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelBranchPicker.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelBranchPicker.kt)

## KeelBranchPicker

Choose another branch from the directory: the field to search by name or place; organizations as a filter ("All"
and one per organization), not as a required step; and the branches in a card, one row per branch with its
organization. Used by whoever acts on branches that are not their own: whoever can everywhere or in their
organizations. The search is done by whoever uses it (`BranchPick` in `foundation:domain`); this only draws it.

[organizationName] gives an organization's name by its id (without it, the id is shown). [onSurface]: inside a white
card or sheet.

| Parameter | Type | Default |
| --- | --- | --- |
| `organizations` | `List<String>` | required |
| `organization` | `String?` | required |
| `query` | `String` | required |
| `results` | `List<BranchOption>` | required |
| `onOrganization` | `(String?) -> Unit` | required |
| `onQuery` | `(String) -> Unit` | required |
| `onPick` | `(BranchOption) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `onSurface` | `Boolean` | `true` |
| `organizationName` | `(String) -> String` | `{ it }` |
