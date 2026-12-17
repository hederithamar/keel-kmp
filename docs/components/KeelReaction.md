# KeelReaction

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelReaction.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelReaction.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelReaction.kt)

## KeelContentEnd

The end of a piece of content with "Love it": an "End of…" line (null if
the content already closes with something of its own) and a 64 dp card with the stamp that is pressed on tap.

[count] is how many people, counting you; it is shown from [minVisible] (before that, a text that invites). [trailing] are
the content's actions (Save, Share), on the right. The same for any content.

| Parameter | Type | Default |
| --- | --- | --- |
| `endLabel` | `String?` | required |
| `liked` | `Boolean` | required |
| `count` | `Int?` | required |
| `onToggle` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `minVisible` | `Int` | `5` |
| `trailing` | `@Composable RowScope.() -> Unit` | `{}` |

## KeelSeal

The stamp: dotted ring and, once marked, the brand fill with the accent heart. When it changes to marked it is stamped
(drops from larger with a bounce and releases five sparkles); when removed it shrinks and fades. Reduced: fade;
off: direct. It does not animate on appearing: only when it changes.

| Parameter | Type | Default |
| --- | --- | --- |
| `stamped` | `Boolean` | required |
| `modifier` | `Modifier` | `Modifier` |
| `size` | `Dp` | `44.dp` |
| `icon` | `SealIcon` | `SealIcon.Heart` |

## KeelStreakPath

"Your consistency": the days in a row and the best streak on top, and the week (Monday to Sunday) as a path of stamps:
the days done stamped with a check mark, today the biggest with the flame, and what is missing dotted. The line is solid
up to today and dotted afterwards.

With [celebrate] (today just added up; once a day) the card comes in, the line advances to today, today's stamp is
pressed (bigger, with sparkles and a ripple) and the number counts up. If it is also a [record] (the streak decides it,
`StreakInfo.isRecord`), "Your best" says "New record!". With [lit] (today was already met) the card is lit:
night and accent.

| Parameter | Type | Default |
| --- | --- | --- |
| `streak` | `Int` | required |
| `best` | `Int` | required |
| `week` | `List<StreakDay>` | required |
| `celebrate` | `Boolean` | required |
| `modifier` | `Modifier` | `Modifier` |
| `lit` | `Boolean` | `false` |
| `record` | `Boolean` | `false` |
