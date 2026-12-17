# KeelDialog

<!-- Generated from core/designsystem/src/commonMain/kotlin/dev/keel/core/designsystem/component/KeelDialog.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`core/designsystem/src/commonMain/kotlin/dev/keel/core/designsystem/component/KeelDialog.kt`](../../core/designsystem/src/commonMain/kotlin/dev/keel/core/designsystem/component/KeelDialog.kt)

## KeelDialog

Design system dialog on top of Material's AlertDialog: `surface`, radius 28, title in `headlineSmall`, text in
`bodyMedium` and text actions on the right.

- Notice: only [confirmLabel].
- Confirm: [confirmLabel] and [dismissLabel].
- Destructive: [destructive] paints the action in `error`.
- With a field: whatever goes in [content], below the text.

| Parameter | Type | Default |
| --- | --- | --- |
| `onDismiss` | `() -> Unit` | required |
| `confirmLabel` | `String` | required |
| `onConfirm` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `title` | `String?` | `null` |
| `text` | `String?` | `null` |
| `dismissLabel` | `String?` | `null` |
| `destructive` | `Boolean` | `false` |
| `confirmEnabled` | `Boolean` | `true` |
| `content` | `(@Composable ColumnScope.() -> Unit)?` | `null` |
