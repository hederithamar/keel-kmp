# Glass

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/Glass.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/Glass.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/Glass.kt)

## rememberGlassState

The glass state of a screen: shared by the content behind it (`glassSource`) and the bars that blur it. One per
screen.

## KeelGlassSurface

Glass container for building custom bars (e.g. a header that grows and compacts).
Blurs whatever is marked with [glassSource] using the same [GlassState].

| Parameter | Type | Default |
| --- | --- | --- |
| `glass` | `GlassState` | required |
| `modifier` | `Modifier` | `Modifier` |
| `kind` | `GlassKind` | `GlassKind.Bar` |
| `/** Glass opacity (0..1). It is read on every frame without recomposing` | `ideal for tying it to scroll. */ opacity: () -> Float` | `{ 1f }` |
| `content` | `@Composable ColumnScope.() -> Unit` | required |

## progressiveBlur

Blurs its own content according to [progress] (0 = sharp, 1 = maximum blur), reading the value on every frame
without recomposing. Used for the hero that stays fixed behind while the content covers it.

| Parameter | Type | Default |
| --- | --- | --- |
| `progress` | `() -> Float` | required |
| `maxRadius` | `Int` | `28` |

## KeelBottomBlur

Glass footer that blurs more and more toward the bottom (from sharp at the top to full blur at the bottom).
It goes behind the floating bars so the content "sinks" as it passes underneath.
[height] is the visible part above the system navigation bar; the inset is added on its own.

| Parameter | Type | Default |
| --- | --- | --- |
| `glass` | `GlassState` | required |
| `height` | `Dp` | required |
| `modifier` | `Modifier` | `Modifier` |
