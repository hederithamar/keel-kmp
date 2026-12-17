# KeelProgressTrack

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelProgressTrack.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelProgressTrack.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelProgressTrack.kt)

Catalog sample "progress" (State), in light and in dark:

![progress, light](../../foundation/designsystem/src/jvmTest/snapshots/progress-light.png) ![progress, dark](../../foundation/designsystem/src/jvmTest/snapshots/progress-dark.png)

## KeelProgressTrack

Rounded progress bar: it fills on appearing (from [from]) and follows [fraction] when it changes. It is drawn, not
re-measured. It takes whatever width it is given.

| Parameter | Type | Default |
| --- | --- | --- |
| `fraction` | `Float` | required |
| `color` | `Color` | required |
| `track` | `Color` | required |
| `modifier` | `Modifier` | `Modifier` |
| `height` | `Dp` | `4.dp` |
| `from` | `Float` | `0f` |
