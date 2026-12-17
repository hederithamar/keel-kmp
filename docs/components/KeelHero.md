# KeelHero

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelHero.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelHero.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelHero.kt)

## KeelHero

Entry banner of a screen: brand gradient with the background art and the texts
on a glass panel that blurs that background. It is a single block per screen, never a list cell.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `HeroModel` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelHero

Hero of a journey (this week's): brand gradient edge to edge, no glass panel,
with the progress bar and the streak. `extraLarge` radius and padding 20.

| Parameter | Type | Default |
| --- | --- | --- |
| `eyebrow` | `String` | required |
| `title` | `String` | required |
| `subtitle` | `String?` | required |
| `progress` | `HeroProgress` | required |
| `modifier` | `Modifier` | `Modifier` |
