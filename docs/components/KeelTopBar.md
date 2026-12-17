# KeelTopBar

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelTopBar.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelTopBar.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelTopBar.kt)

Catalog sample "top-bar" (Structure), in light and in dark:

![top-bar, light](../../foundation/designsystem/src/jvmTest/snapshots/top-bar-light.png) ![top-bar, dark](../../foundation/designsystem/src/jvmTest/snapshots/top-bar-dark.png)

## KeelTopBar

DS top bar. With [glass] it is glass: content marked with [glassSource]
looks blurred as it passes underneath (put the list behind it using the Scaffold padding
as contentPadding). Without [glass] it is solid.

Actions are identified by id ([dev.keel.foundation.designsystem.model.TopBarAction.id]),
the same way they would arrive through SDUI.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `TopBarModel` | required |
| `modifier` | `Modifier` | `Modifier` |
| `onBack` | `() -> Unit` | `{}` |
| `onAction` | `(actionId: String) -> Unit` | `{}` |
| `glass` | `GlassState?` | `null` |
| `/** Another background for the bar (transparent over a changing background, like the streak theme). Null` | `the usual one. */ containerColor: Color?` | `null` |
| `after the actions` | `what does not fit in a [TopBarAction] (the "⋯" menu for user-published content). */ trailing: @Composable () -> Unit` | `{}` |
