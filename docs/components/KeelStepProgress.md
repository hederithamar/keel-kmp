# KeelStepProgress

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelStepProgress.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelStepProgress.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelStepProgress.kt)

Catalog sample "progress" (State), in light and in dark:

![progress, light](../../foundation/designsystem/src/jvmTest/snapshots/progress-light.png) ![progress, dark](../../foundation/designsystem/src/jvmTest/snapshots/progress-dark.png)

## KeelStepProgress

Progress by steps. [current] is the index of the current step (0 = first). With [StepProgressStyle.Bar] the segments
fill up to and including [current]; with [StepProgressStyle.Dots], the previous ones go as done.
The bar takes whatever width it is given; the dots, only their own. With [onBrand] (over the brand blue, like the
welcome screen), the dots are white and the current one gold.

| Parameter | Type | Default |
| --- | --- | --- |
| `total` | `Int` | required |
| `current` | `Int` | required |
| `modifier` | `Modifier` | `Modifier` |
| `style` | `StepProgressStyle` | `StepProgressStyle.Dots` |
| `onBrand` | `Boolean` | `false` |
| `/** In the bar` | `tapping a segment goes to that step` | required |
| `it is not tappable. */ onSelect` | `((index: Int) -> Unit)?` | `null` |
| `canSelect` | `(index: Int) -> Boolean` | `{ true }` |
| `/** In the bar` | `the color of what has advanced (its color family's); without it` | required |
| `the primary action's. */ barColor` | `Color?` | `null` |

## KeelStepDot

28 circle with a step's number: done (check mark on `success`), the current one (12 % disc) or pending.

| Parameter | Type | Default |
| --- | --- | --- |
| `number` | `Int` | required |
| `state` | `StepState` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelStepHeader

The head of a journey through named steps (building an order: "Day", "Products", "Delivery"…): the segment
bar (the done ones and the current one in `actionPrimary`, they fill on arrival) and below the name of each step, the
current one highlighted and the done ones with "✓". The steps for which [canGoTo] says yes (by default, the previous ones)
can be tapped and call [onStep] with their index.

| Parameter | Type | Default |
| --- | --- | --- |
| `steps` | `List<String>` | required |
| `current` | `Int` | required |
| `onStep` | `(Int) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `canGoTo` | `(Int) -> Boolean` | `{ it < current },` |
