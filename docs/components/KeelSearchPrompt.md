# KeelSearchPrompt

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSearchPrompt.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSearchPrompt.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSearchPrompt.kt)

## KeelSearchPrompt

The entry to a section that is used by searching, as a banner: brand block
in one row with the eyebrow, the question in Literata, the hint ([SearchPromptModel.hint]) and, on the right, its
still stamp ([SearchPromptModel.motif], one of [HeroMotifs]). The whole card opens [SearchPromptModel.action], where the actual typing happens.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `SearchPromptModel` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
