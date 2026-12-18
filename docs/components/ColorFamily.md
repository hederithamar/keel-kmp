# ColorFamily

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/ColorFamily.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/ColorFamily.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/ColorFamily.kt)

## isDarkTheme

Whether the app is drawing its dark theme right now: for a project's own pieces that draw differently in the dark.

## KeelFamilyArt

A family's tile: its gradient and, at the top right, a dot of [ColorFamily.glow] with two rings. Whoever uses it
sets the size and clips it.

| Parameter | Type | Default |
| --- | --- | --- |
| `family` | `ColorFamily` | required |
| `modifier` | `Modifier` | `Modifier` |
