# KeelDirectory

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelDirectory.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelDirectory.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelDirectory.kt)

Catalog sample "locks" (State), in light and in dark:

![locks, light](../../foundation/designsystem/src/jvmTest/snapshots/locks-light.png) ![locks, dark](../../foundation/designsystem/src/jvmTest/snapshots/locks-dark.png)

## KeelPeopleList

List of people on a card: initials (or photo), name, role and email or call buttons.

| Parameter | Type | Default |
| --- | --- | --- |
| `people` | `List<PersonModel>` | required |
| `onAction` | `(String) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelContactCard

Featured action with its context: eyebrow, title, text, primary button and secondary links.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `ContactCardModel` | required |
| `onAction` | `(String) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelResourceRow

A resource: cover (or "PDF"), title, who it is for, and an arrow or download.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `ResourceItemModel` | required |
| `onAction` | `(String) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelTileGrid

2-column grid: number or one-line title; one can be marked ("Tu grupo").

| Parameter | Type | Default |
| --- | --- | --- |
| `tiles` | `List<TileModel>` | required |
| `onAction` | `(String) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelTileCarousel

Square cards in a scrolling row. With an image, the logo fills the card; without one,
the tone color with its icon on top and the name below.

| Parameter | Type | Default |
| --- | --- | --- |
| `tiles` | `List<TileModel>` | required |
| `onAction` | `(String) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelTileCircles

Circles in a scrolling row, with the name below: the logo ([TileModel.imageUrl])
fills the circle; without it, the line icon in the brand color on the secondary surface. More discreet than the verticals' cards.

| Parameter | Type | Default |
| --- | --- | --- |
| `tiles` | `List<TileModel>` | required |
| `onAction` | `(String) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelTileApps

Launcher-style 4-column grid ("All"): the destination's icon ([KeelAppIcon]: its identity color,
or [TileModel.background] if it is a vertical) and the name below (up to two lines). The first time, the tiles appear one after another with a short bounce
([popIn], respects the motion level); on returning to the screen they do not.

| Parameter | Type | Default |
| --- | --- | --- |
| `tiles` | `List<TileModel>` | required |
| `onAction` | `(String) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
