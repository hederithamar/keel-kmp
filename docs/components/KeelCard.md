# KeelCard

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelCard.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelCard.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelCard.kt)

Catalog sample "card" (Content), in light and in dark:

![card, light](../../foundation/designsystem/src/jvmTest/snapshots/card-light.png) ![card, dark](../../foundation/designsystem/src/jvmTest/snapshots/card-dark.png)

## KeelCard

DS card: icon/emoji on the left, title, subtitle and an optional arrow.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `CardModel` | required |
| `modifier` | `Modifier` | `Modifier` |
| `onClick` | `(() -> Unit)?` | `null` |
