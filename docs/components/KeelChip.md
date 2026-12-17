# KeelChip

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelChip.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelChip.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelChip.kt)

Catalog sample "chips" (Actions), in light and in dark:

![chips, light](../../foundation/designsystem/src/jvmTest/snapshots/chips-light.png) ![chips, dark](../../foundation/designsystem/src/jvmTest/snapshots/chips-dark.png)

## KeelChip

DS selectable chip (filters, categories). [compact] makes it shorter (32dp) and with 12sp text, to
fit many in few rows (the hub's groups). With `icon`, the line icon goes on the left.

States:
- Without [onClick] it is **read-only**: `surfaceSecondary` background, no border and it cannot be tapped.
- With [enabled] false it is **disabled**: same drawing, `textSecondary` text at 50 %.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `ChipModel` | required |
| `onClick` | `(() -> Unit)?` | required |
| `modifier` | `Modifier` | `Modifier` |
| `compact` | `Boolean` | `false` |
| `enabled` | `Boolean` | `true` |

## KeelSegments

Options in equal segments (44 high, radius 10) that share the width: to pick one among a few
(a scale, yes/no). The chosen one has a `surfaceSecondary` background, a 2 border in `actionPrimary` and bold text.

| Parameter | Type | Default |
| --- | --- | --- |
| `options` | `List<String>` | required |
| `selected` | `Int?` | required |
| `onSelect` | `(Int) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelSegmented

Selector for a few views of the same thing (e.g. "Upcoming · Past"): a gray rail with equal-width options and the
chosen one on a white pill that slides to it ([rememberGlide]). Unlike [KeelSegments]
(separate buttons with a border, for answering a scale), this one changes what is shown below.

With [eyebrows], each option carries its small label on top and the option is what was chosen at that step ("BRAND
Acme · MODEL 3 · SIZE —"). Each option carries `testTag("[tag].i")` if [tag] is given.

| Parameter | Type | Default |
| --- | --- | --- |
| `options` | `List<String>` | required |
| `selected` | `Int` | required |
| `onSelect` | `(Int) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `eyebrows` | `List<String>?` | `null` |
| `tag` | `String?` | `null` |
