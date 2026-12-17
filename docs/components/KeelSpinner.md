# KeelSpinner

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSpinner.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSpinner.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSpinner.kt)

## rememberSpinner

Spins while [loading] is `true` and, when it ends, **closes its turn while braking** instead of stopping dead. With
reduced motion it spins but goes away instantly; with no motion, it does not spin.

| Parameter | Type | Default |
| --- | --- | --- |
| `loading` | `Boolean` | required |

## KeelSpinner

The app's loading indicator: an arc that spins. It does not remove itself: it is shown while [SpinnerState.visible].

```
val spinner = rememberSpinner(loading)
if (spinner.visible) KeelSpinner(spinner) else Text("Save")
```

| Parameter | Type | Default |
| --- | --- | --- |
| `state` | `SpinnerState` | required |
| `modifier` | `Modifier` | `Modifier` |
| `color` | `Color` | `LocalContentColor.current` |
| `size` | `Dp` | `20.dp` |
| `strokeWidth` | `Dp` | `2.dp` |

## KeelSpinner

The single-line one, for where nothing takes over: `KeelSpinner(loading = true)`.

| Parameter | Type | Default |
| --- | --- | --- |
| `loading` | `Boolean` | required |
| `modifier` | `Modifier` | `Modifier` |
| `color` | `Color` | `LocalContentColor.current` |
| `size` | `Dp` | `20.dp` |
| `strokeWidth` | `Dp` | `2.dp` |
