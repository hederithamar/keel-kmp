# KeelTopics

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelTopics.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelTopics.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelTopics.kt)

## KeelTopicCard

Card that answers a question: eyebrow, title or big number, chips or rows, and a link.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `TopicCardModel` | required |
| `onAction` | `(String) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelNumberedCard

Numbered item: number in the accent color, title, phrase and fact.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `NumberedItemModel` | required |
| `onAction` | `(String) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelAccordion

Collapsible group: the title always visible, the blocks when opened. It remembers whether it was open.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `AccordionItemModel` | required |
| `key` | `String` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelChipGroup

Large chips grouped with their label: an index by topic.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `ChipGroupModel` | required |
| `onAction` | `(String) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelHighlight

Brand block with the essentials ("In brief").

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `HighlightModel` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelNextLink

"Next: 2. God" at the end of a reading.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `NextLinkModel` | required |
| `onAction` | `(String) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
