# KeelButton

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelButton.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelButton.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelButton.kt)

Catalog sample "buttons" (Actions), in light and in dark:

![buttons, light](../../foundation/designsystem/src/jvmTest/snapshots/buttons-light.png) ![buttons, dark](../../foundation/designsystem/src/jvmTest/snapshots/buttons-dark.png)

## KeelButton

DS button. Primary, secondary (outlined) or text, per [ButtonModel.style]. The text one (the soft way out: "Not
now", "Better not", "Later") is the same size as the primary: full width, 52 high and the text centered, so that
under another button it reads as its partner and is just as easy to tap. In a line of text ("Already have an
account? Sign in", "Duplicate") it goes with `fullWidth = false`.

[accent] changes the action's color to that of a color family ([ColorFamily]): the primary is filled with it and the
secondary takes it for its text and border.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `ButtonModel` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `accent` | `ColorFamily?` | `null` |

## KeelButtonStack

A button and its soft way out ("Yes, add it" and "Better not"): one under the other with 4 between them. The text one
has no background, so its text is already set apart; with more space it would look like another section.

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |
| `content` | `@Composable ColumnScope.() -> Unit` | required |
