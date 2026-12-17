# KeelMark

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelMark.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelMark.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelMark.kt)

## KeelMarkIcon

The logo in [color]. With [loading], a light runs through its shapes one after another (the faint ones light up and return to their
tone), so it starts out the same as the still logo of the system launch; if the brand has a comet (`[comet]` in
`config/brand.toml`), the comet runs along its path instead, faster and with a longer tail on faster segments. With
animations off, it stays still.

| Parameter | Type | Default |
| --- | --- | --- |
| `color` | `Color` | required |
| `modifier` | `Modifier` | `Modifier` |
| `loading` | `Boolean` | `false` |

## KeelBrandSplash

The brand splash: plain `brand` background (same as the system launch, so the handoff goes unnoticed) and the
logo of [SplashMarkSize] centered ([SplashMarkY]). The system launch (Android and iOS) draws the same
logo in the same place and size, so it shows from the first instant and does not jump at the handoff. Below, [label]
(the phase) or [below] (e.g. an error with "Retry"), without moving the logo.

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |
| `loading` | `Boolean` | `true` |
| `label` | `String?` | `null` |
| `below` | `(@Composable () -> Unit)?` | `null` |
