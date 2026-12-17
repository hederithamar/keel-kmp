# KeelSpotlight

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSpotlight.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSpotlight.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSpotlight.kt)

## TipReveal

How to show [id] when it is not on screen yet (home's navigation only exists when scrolling down): the walkthrough does not
skip that mark, it calls [reveal] and waits for it to appear. It goes on something that is always there (the screen), not on the
element.

| Parameter | Type | Default |
| --- | --- | --- |
| `id` | `String` | required |
| `reveal` | `suspend () -> Unit` | required |

## KeelSpotlight

The walkthrough's and what's-new items' mark: darkens the whole screen
except [hole] (in window coordinates, e.g. from [TipAnchors.boundsOf]), gives it an outline in the accent and places [card]
below the hole or, if it does not fit, above.

- It takes the whole screen and keeps the touches: the app underneath does not respond while it is up.
- The scrim comes in with a fade and the hole slides when the mark changes ([rememberSmooth]); the card, with [popIn].
  Without motion, everything appears in place.

| Parameter | Type | Default |
| --- | --- | --- |
| `hole` | `Rect` | required |
| `modifier` | `Modifier` | `Modifier` |
| `/** The card's color` | `the tip pointing at the hole goes the same (the [KeelTipCard] bubble is in the brand color). */ pointer: Color` | `KeelTheme.colors.brand.color` |
| `card` | `@Composable () -> Unit` | required |

## KeelTipCard

A mark's bubble: card in the brand color, so it is not confused
with the app's white cards.
- On top, the walkthrough's progress ([step] of [steps]) in segments across the width with "2/4" on the right; a what's-new item, with no
  progress, carries [eyebrow] ("New").
- Title, text and, below, [secondary] ("Skip", "See it") as text on the left and [primary] ("Next →",
  "Done", "Got it") in an accent pill on the right.

| Parameter | Type | Default |
| --- | --- | --- |
| `title` | `String` | required |
| `text` | `String` | required |
| `primary` | `String` | required |
| `onPrimary` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `step` | `Int?` | `null` |
| `steps` | `Int?` | `null` |
| `eyebrow` | `String?` | `null` |
| `secondary` | `String?` | `null` |
| `onSecondary` | `() -> Unit` | `{}` |
