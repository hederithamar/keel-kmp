# KeelCard

<!-- Generated from core/designsystem/src/commonMain/kotlin/dev/keel/core/designsystem/component/KeelCard.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`core/designsystem/src/commonMain/kotlin/dev/keel/core/designsystem/component/KeelCard.kt`](../../core/designsystem/src/commonMain/kotlin/dev/keel/core/designsystem/component/KeelCard.kt)

Catalog sample "card" (Content), in light and in dark:

![card, light](../../core/designsystem/src/jvmTest/snapshots/card-light.png) ![card, dark](../../core/designsystem/src/jvmTest/snapshots/card-dark.png)

## KeelCard

DS card: icon/emoji on the left, title, subtitle and an optional arrow.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `CardModel` | required |
| `modifier` | `Modifier` | `Modifier` |
| `onClick` | `(() -> Unit)?` | `null` |
