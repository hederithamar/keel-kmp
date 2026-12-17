# CitedText

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/CitedText.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/CitedText.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/CitedText.kt)

## CitedText

A text with its references underlined and tappable: the project's [ReferenceLinker] finds them. For the screen
reader each one is a link. Whatever is not recognized stays as text. [loose]: the text is only references.
[quiet]: the reference looks the same as the rest of the text (inside a card, where an underline breaks its style)
but still opens when tapped and the screen reader announces it as a link.

| Parameter | Type | Default |
| --- | --- | --- |
| `text` | `String` | required |
| `style` | `TextStyle` | required |
| `color` | `Color` | required |
| `modifier` | `Modifier` | `Modifier` |
| `loose` | `Boolean` | `false` |
| `quiet` | `Boolean` | `false` |
