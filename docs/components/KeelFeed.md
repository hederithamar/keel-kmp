# KeelFeed

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelFeed.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelFeed.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelFeed.kt)

## KeelLocationHeader

"Home Av. Reforma 123 ⌄" with the profile avatar on the right and, if the app has an inbox ([onInboxClick]), a
bell with a dot when there is [unread] content.
[overMedia] (0..1): how much it sits over an image; adds translucent pills so it stays readable.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `LocationHeaderModel` | required |
| `onLocationClick` | `() -> Unit` | required |
| `onProfileClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `overMedia` | `Float` | `0f` |
| `onInboxClick` | `(() -> Unit)?` | `null` |
| `unread` | `Int` | `0` |

## KeelInfoRow

One-line row: icon, title, message in the action color and arrow.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `InfoRowModel` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelSectionTitle

Feed section title with a subtitle and the "see more" circle. With an action, the whole row is tappable (title,
subtitle and arrow), not just the circle: it is a bigger target and it is what the person tries.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `SectionTitleModel` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelStoreCard

Store card: image (or art), name, time and rating.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `StoreCardModel` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelPromoBanner

Carousel banner: block in the theme color ([PromoBannerModel.tone]) with eyebrow, title in Literata and thin arcs.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `PromoBannerModel` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelCampaignBanner

Full-width campaign banner: the mission palette (turquoise and gold) with a button.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `CampaignBannerModel` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
