# KeelOptionGroup

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelOptionGroup.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelOptionGroup.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelOptionGroup.kt)

## KeelOptionGroup

A group of options (Profile): the title as a section title and its plain rows
in a card with a border: the name on the left and, on the right, the value in gray ("Center", "All") or a counter
in red, with its arrow. A long value goes below the name.

[layout] [OPTION_LAYOUT_TILES]: the options as gradient cards that scroll ("Yours"). Rows with
[OptionModel.style] go outside the card: `featured` as a row with a cover ("Your role"), `button` as a button
with a border and `danger` in red, centered. [footer]: a small centered note at the end (the app's version).

| Parameter | Type | Default |
| --- | --- | --- |
| `title` | `String?` | required |
| `items` | `List<OptionModel>` | required |
| `onClick` | `(OptionModel) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `layout` | `String?` | `null` |
| `footer` | `String?` | `null` |
