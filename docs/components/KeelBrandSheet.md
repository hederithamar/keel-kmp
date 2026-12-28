# KeelBrandSheet

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelBrandSheet.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelBrandSheet.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelBrandSheet.kt)

## KeelBrandSheet

The frame of the entry screens (sign-in, welcome and "All set"): at the top, over the background supplied by
whoever uses it (the brand blue), the [hero]; below, a white sheet with [sheet]. The sheet takes what its content
needs and the hero settles into what is left, with a minimum; if its content does not fit (a long title on a small
screen), the hero grows instead of being cut and everything slides with [scroll]. That is why the hero's content uses
`heightIn(min = height)` and not `fillMaxSize()`. [spacing] separates what is on the sheet. The hero receives its height, in case something (the sunset) shrinks with it.

| Parameter | Type | Default |
| --- | --- | --- |
| `hero` | `@Composable BoxScope.(height: Dp) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `scroll` | `ScrollState` | `rememberScrollState()` |
| `spacing` | `Dp` | `Spacing.m` |
| `sheet` | `@Composable ColumnScope.() -> Unit` | required |

## KeelBackdrop

The background of a [KeelBrandSheet] hero: a grid of dots that starts in the top right corner and fades out toward
the text ([progress] from 0 to 1: it keeps spreading; at 1 it is complete). It is neutral on purpose: a project
puts its illustration in its `AppLook.backdrop`, and it is drawn here instead of the dots. It shrinks with the hero's height ([heroHeight]); if the hero reaches the top, whoever
uses it passes the status bar margin in [modifier].

| Parameter | Type | Default |
| --- | --- | --- |
| `progress` | `Float` | required |
| `heroHeight` | `Dp` | required |
| `modifier` | `Modifier` | `Modifier` |
