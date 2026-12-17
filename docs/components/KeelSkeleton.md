# KeelSkeleton

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSkeleton.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSkeleton.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSkeleton.kt)

Catalog sample "skeleton" (State), in light and in dark:

![skeleton, light](../../foundation/designsystem/src/jvmTest/snapshots/skeleton-light.png) ![skeleton, dark](../../foundation/designsystem/src/jvmTest/snapshots/skeleton-dark.png)

## KeelSkeleton

Loading block with a shine that sweeps across the surface. The shine is read in drawBehind:
it animates without recomposing. The skeletons below mimic the real size of each section so
there are no jumps when the data arrives. It is not shown during the first [SkeletonDelayMs] ms: a load that arrives
right away does not flicker.

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |
| `shape` | `Shape` | `RoundedCornerShape(KeelTheme.shapes.medium.dp)` |

## KeelChipRowSkeleton

While a row of chips loads: four pills the height of a chip.

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |

## KeelInfoRowSkeleton

While a data row loads: its icon and two texts, in a row.

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |

## KeelStoreCarouselSkeleton

While a carousel with a title loads: the title line and its cards in a row.

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |

## KeelBannerCarouselSkeleton

While a carousel of covers loads: two wide cards.

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |

## KeelCardListSkeleton

Same shape as a [KeelCard] list (`card_list` section), with or without a title on top.

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |
| `count` | `Int` | `4` |
| `showHeader` | `Boolean` | `false` |

## KeelShortcutCardsSkeleton

Same shape as [KeelShortcutCards] (`shortcut_cards` section): the title and cards two by two.

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |
| `count` | `Int` | `2` |
| `showHeader` | `Boolean` | `false` |

## KeelCampaignBannerSkeleton

Same shape as [KeelCampaignBanner] (`campaign_banner` section).

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |

## KeelTextLinesSkeleton

A few lines of text: the last one shorter, like a paragraph.

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |
| `lines` | `Int` | `3` |
| `lineHeight` | `Dp` | `14.dp` |

## KeelDocumentSkeleton

A reading screen (an article, a notice): the label, the title on two lines, a
line of data, a card (the key idea) and paragraphs. [padded]: with the side margin (if the screen does not add it).

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |
| `padded` | `Boolean` | `true` |
| `card` | `Boolean` | `true` |

## KeelListSkeleton

A list of rows (notices, branches, roles): [count] rows with their mark on the left
([leading]: a box or a number) and two lines, in a card like the app's lists.

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |
| `count` | `Int` | `6` |
| `leading` | `Boolean` | `true` |
| `header` | `Boolean` | `false` |
| `padded` | `Boolean` | `false` |
| `announce` | `Boolean` | `true` |

## KeelCoverListSkeleton

Something with a cover and parts: the cover (a tall block), the title, a line and the list of its parts.

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |
| `count` | `Int` | `5` |
| `padded` | `Boolean` | `true` |

## KeelCardsSkeleton

Cards one below another (a catalog, an agenda): [count] cards of [height].

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |
| `count` | `Int` | `3` |
| `height` | `Dp` | `112.dp` |
| `header` | `Boolean` | `true` |
| `padded` | `Boolean` | `false` |

## KeelVideoSkeleton

A video (Live, a recording): the 16:9 player and below it its title and data.

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |
