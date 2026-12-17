# KeelTypeRow

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelTypeRow.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelTypeRow.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelTypeRow.kt)

## KeelTypeRow

A row with a cover. [family] gives the cover and the colors; without it, the cover is the square with [icon].
An [actionLabel] without "›" gets one appended; with [done], the action is "✓ Done". [tag] is its testTag. [slim]: the thin row
(small 40 cover, less spacing), for something secondary under something else (what you opened last).

| Parameter | Type | Default |
| --- | --- | --- |
| `title` | `String` | required |
| `onClick` | `(() -> Unit)?` | required |
| `modifier` | `Modifier` | `Modifier` |
| `family` | `ColorFamily?` | `null` |
| `eyebrow` | `String?` | `null` |
| `detail` | `String?` | `null` |
| `actionLabel` | `String?` | `null` |
| `done` | `Boolean` | `false` |
| `icon` | `String?` | `null` |
| `tag` | `String?` | `null` |
| `tinted` | `Boolean` | `true` |
| `slim` | `Boolean` | `false` |

## KeelTypeRowDivider

The divider between rows of a card: it starts where the text starts (after the cover).

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |

## KeelTypeRowCard

The white card that groups rows (with a border, 16 corners).

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |
| `content` | `@Composable () -> Unit` | required |
