# KeelCountdownRing

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelCountdownRing.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelCountdownRing.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelCountdownRing.kt)

## KeelCountdownRing

A countdown of [seconds] seconds: a ring that empties backwards (counterclockwise, from the top) with the
remaining second in the center. While [running], it counts; on reaching zero it calls [onDone]. If it stops
running, it pauses. With motion off, the ring drops second by second instead of sliding.

| Parameter | Type | Default |
| --- | --- | --- |
| `seconds` | `Int` | required |
| `running` | `Boolean` | required |
| `onDone` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `size` | `Dp` | `56.dp` |
