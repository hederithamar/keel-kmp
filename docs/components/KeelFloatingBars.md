# KeelFloatingBars

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelFloatingBars.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelFloatingBars.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelFloatingBars.kt)

## KeelSearchBar

The floating entry to Search: a button with rotating suggestions (vertical animation) and glass. It has the shape of
[KeelSearchField] (height 48, 20 magnifier in gray, pill) so it reads as the same search; tapping it opens Search,
and with `keelSharedBounds("search")` it grows into its field.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `SearchBarModel` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `glass` | `GlassState?` | `null` |

## KeelNoticePill

Floating notice (promo, order in progress…) with an optional counter.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `NoticeModel` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `glass` | `GlassState?` | `null` |

## KeelScrollToTopButton

"Back to top" pill.

| Parameter | Type | Default |
| --- | --- | --- |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
