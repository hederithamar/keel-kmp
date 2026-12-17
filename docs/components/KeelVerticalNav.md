# KeelVerticalNav

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelVerticalNav.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelVerticalNav.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelVerticalNav.kt)

## KeelVerticalNav

Row of verticals. [compact] = false: large color cards with icon and name (top of the home).
[compact] = true: icons with a name, for the fixed version under the header when scrolling.

| Parameter | Type | Default |
| --- | --- | --- |
| `items` | `List<VerticalItemModel>` | required |
| `compact` | `Boolean` | required |
| `onClick` | `(VerticalItemModel) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelVerticalCard

Large card for a vertical: tone color, icon on top and the full name below (up to three lines).
They are the stars of the hub; when scrolling they become the compact row ([KeelVerticalChip]).

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `VerticalItemModel` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelVerticalChip

A vertical in the hub row: its icon in a circle and its name below. It shrinks a little when tapped.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `VerticalItemModel` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelVerticalMorphRow

The vertical row that collapses: with [progress] 0 they are large cards (color, icon and name inside); with
1, 40dp squares with the name below (the top bar's fixed row). In between, each card shrinks toward its
square, the icon gets smaller and the name moves from inside to below. A single row: horizontal scroll is preserved.

| Parameter | Type | Default |
| --- | --- | --- |
| `items` | `List<VerticalItemModel>` | required |
| `progress` | `Float` | required |
| `onClick` | `(VerticalItemModel) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
