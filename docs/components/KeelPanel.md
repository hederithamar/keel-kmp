# KeelPanel

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelPanel.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelPanel.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelPanel.kt)

Catalog sample "rows" (Content), in light and in dark:

![rows, light](../../foundation/designsystem/src/jvmTest/snapshots/rows-light.png) ![rows, dark](../../foundation/designsystem/src/jvmTest/snapshots/rows-dark.png)

## KeelPanel

Design system panel: rounded surface (`large`) with `m` padding and its children in a column with `s` gap.
[outlined] swaps the fill for a 1 border in `border`, for a secondary block over the background.
[color] replaces the fill (e.g. a brand panel); it does not apply with [outlined].

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |
| `outlined` | `Boolean` | `false` |
| `color` | `Color?` | `null` |
| `content` | `@Composable ColumnScope.() -> Unit` | required |
