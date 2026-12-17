# KeelProgressTrack

<!-- Generated from core/designsystem/src/commonMain/kotlin/dev/keel/core/designsystem/component/KeelProgressTrack.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`core/designsystem/src/commonMain/kotlin/dev/keel/core/designsystem/component/KeelProgressTrack.kt`](../../core/designsystem/src/commonMain/kotlin/dev/keel/core/designsystem/component/KeelProgressTrack.kt)

Catalog sample "progress" (State), in light and in dark:

![progress, light](../../core/designsystem/src/jvmTest/snapshots/progress-light.png) ![progress, dark](../../core/designsystem/src/jvmTest/snapshots/progress-dark.png)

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
