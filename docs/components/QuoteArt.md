# QuoteArt

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/QuoteArt.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/QuoteArt.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/QuoteArt.kt)

## QuoteArt

A quote with its [design]: the background, the drawing and the text in place, from [maxSize] down to whatever fits (never less
than [minSize]). It is the same piece on a card ([caption] null) and in the shared image. With
[quoted] false, without the design's «» marks: the text is not a quotation.

| Parameter | Type | Default |
| --- | --- | --- |
| `text` | `String` | required |
| `design` | `Design` | required |
| `maxSize` | `TextUnit` | required |
| `minSize` | `TextUnit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `caption` | `QuoteArtCaption?` | `null` |
| `quoted` | `Boolean` | `true` |
