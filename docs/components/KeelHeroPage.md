# KeelHeroPage

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelHeroPage.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelHeroPage.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelHeroPage.kt)

## KeelHeroPage

A screen with a hero (onboarding, Notices, My roles): on top, the brand-blue hero with [top]
(the back row or the progress), the gold motif ([motif], one of [HeroMotifs]), [eyebrow], [title] and [detail];
[heroExtra] goes at the end of the hero (the search, the figures). Below, over the light background with
rounded corners, [content]; [bottom] (the buttons) stays fixed at the bottom and the rest scrolls.

It paints the full height: whoever uses it adds no system insets (it adds them itself: the clock at the top and the
navigation bar and keyboard at the bottom).

| Parameter | Type | Default |
| --- | --- | --- |
| `eyebrow` | `String` | required |
| `title` | `String` | required |
| `modifier` | `Modifier` | `Modifier` |
| `detail` | `String?` | `null` |
| `motif` | `String?` | `null` |
| `scroll` | `ScrollState` | `rememberScrollState()` |
| `top` | `@Composable RowScope.() -> Unit` | `{}` |
| `heroExtra` | `@Composable ColumnScope.() -> Unit` | `{}` |
| `bottom` | `@Composable ColumnScope.() -> Unit` | `{}` |
| `content` | `@Composable ColumnScope.() -> Unit` | required |

## KeelHeroBack

The back control in the hero's top row, as on each platform: on iOS the text with its chevron ("‹ Profile", [label]
is "Profile"); on Android and desktop the Material arrow, same as in the top bar ([KeelTopBar]). The arrow
says "Back" to screen reader users, like the bar's.

| Parameter | Type | Default |
| --- | --- | --- |
| `label` | `String` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelTileRow

A row of the sheet's cards (Notices, My roles, onboarding): a small 40 cover with the color
of its family ([family]) or an icon ([icon], a `KeelIcons` name), [eyebrow], [title], [detail] and, on the right,
[trailing] (a switch, an action, the arrow). The whole row is tappable if there is [onClick]. They go in [KeelTypeRowCard], separated
with [KeelTileRowDivider].

| Parameter | Type | Default |
| --- | --- | --- |
| `title` | `String` | required |
| `modifier` | `Modifier` | `Modifier` |
| `family` | `ColorFamily?` | `null` |
| `icon` | `String?` | `null` |
| `eyebrow` | `String?` | `null` |
| `detail` | `String?` | `null` |
| `onClick` | `(() -> Unit)?` | `null` |
| `leading` | `(@Composable () -> Unit)?` | `null` |
| `trailing` | `@Composable RowScope.() -> Unit` | `{}` |

## KeelTileRowDivider

The divider between [KeelTileRow] rows: it starts where the text starts; with [withTile] false, from the edge.

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |
| `withTile` | `Boolean` | `true` |

## KeelHeroStat

A figure over the hero (My roles: "2 roles"): the big number and its name, in a glass box.

| Parameter | Type | Default |
| --- | --- | --- |
| `value` | `String` | required |
| `label` | `String` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelSheetLabel

The title of a group on the sheet ("I HAVE A CODE", "TIME"): eyebrow in the gold ink.

| Parameter | Type | Default |
| --- | --- | --- |
| `text` | `String` | required |
| `modifier` | `Modifier` | `Modifier` |
