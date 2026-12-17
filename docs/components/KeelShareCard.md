# KeelShareCard

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelShareCard.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelShareCard.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelShareCard.kt)

## KeelShareCard

Something to share in a carousel (`article_carousel` with `layout` `"share"`, "To share" on home): its first
image in vertical, just as it is shared ([CardArt]), and below the small label ("Idea of the day · 3") and the title
(the topic).

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `ArticleCardModel` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## CardArt

The first image of something to share, drawn with [design]: the phrase alone, with its footer and signature below.

| Parameter | Type | Default |
| --- | --- | --- |
| `text` | `String` | required |
| `art` | `CardArtModel` | required |
| `design` | `Design` | required |
| `modifier` | `Modifier` | `Modifier` |
