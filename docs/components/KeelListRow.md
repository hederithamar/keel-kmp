# KeelListRow

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelListRow.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelListRow.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelListRow.kt)

Catalog sample "rows" (Content), in light and in dark:

![rows, light](../../foundation/designsystem/src/jvmTest/snapshots/rows-light.png) ![rows, dark](../../foundation/designsystem/src/jvmTest/snapshots/rows-dark.png)

## KeelListRow

Design system list row: optional icon in its 36 box, title and subtitle, and at the end an arrow
([showChevron]) or whatever [trailing] passes (e.g. [KeelListRowValue]). No background of its own: the container decides
(a `surface` group, a card or the screen background). Minimum height 60.

[tint] colors the icon and its box (`actionPrimary` by default); [titleColor] allows the title of a destructive
action. [maxLines] applies to title and subtitle.

| Parameter | Type | Default |
| --- | --- | --- |
| `title` | `String` | required |
| `modifier` | `Modifier` | `Modifier` |
| `subtitle` | `String?` | `null` |
| `icon` | `ImageVector?` | `null` |
| `iconStyle` | `ListRowIconStyle` | `ListRowIconStyle.Tinted` |
| `tint` | `Color?` | `null` |
| `titleColor` | `Color?` | `null` |
| `maxLines` | `Int` | `Int.MAX_VALUE` |
| `showChevron` | `Boolean` | `false` |
| `minHeight` | `Dp` | `60.dp` |
| `contentPadding` | `PaddingValues` | `PaddingValues(horizontal = Spacing.m, vertical = 12.dp)` |
| `onClick` | `(() -> Unit)?` | `null` |
| `trailing` | `(@Composable RowScope.() -> Unit)?` | `null` |

## KeelListRowValue

The value on the right of a [KeelListRow]: two short lines aligned to the end (e.g. "Center" / "Zone 1").

| Parameter | Type | Default |
| --- | --- | --- |
| `top` | `String` | required |
| `modifier` | `Modifier` | `Modifier` |
| `bottom` | `String?` | `null` |
| `topColor` | `Color` | `KeelTheme.colors.textSecondary.color` |
| `bottomColor` | `Color` | `KeelTheme.colors.textSecondary.color` |
