# KeelEditorial

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelEditorial.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelEditorial.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelEditorial.kt)

## KeelArticleCard

Article for a carousel: cropped image (or, without it, the quote with a design from [Designs]), category, title in Literata and date.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `ArticleCardModel` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelQuoteCard

A quote on a surface: the text in italic Literata and where it comes from below.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `QuoteModel` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelRichBlock

A block of long reading, with the side margin [inset] included. Literata for content; the quotes
in small chips under their paragraph, so they do not compete with the text.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `RichBlockModel` | required |
| `modifier` | `Modifier` | `Modifier` |
| `inset` | `Dp` | `Spacing.l` |
