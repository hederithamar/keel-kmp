# KeelCampaignHero

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelCampaignHero.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelCampaignHero.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelCampaignHero.kt)

## KeelCampaignHero

Edge-to-edge campaign hero (also behind the status bar).
[scrollProgress] (0..1) is how much the content has covered it: the media blurs and the button
fades, all read per frame without recomposing. [bottomInset] leaves free the part covered by the
content sheet so the button stays visible.

[topInset]: what covers the top (the status bar and the app bar). In the brand hero the text does not rise above it:
a long title shrinks its font size until it fits.

[onSecondaryBounds]: where the second button ended up (in window coordinates). In the hubs the list sits over the
hero and handles touches; with this it knows when the touch was on the button (share) and not on the rest of the hero.

[onNaturalHeight]: in the brand hero, the height (px) it needs for its content with no empty space above, or 0 if
it no longer fits (it needs its full height); whoever lays it out can adjust to that (the hubs with the segments on top).

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `CampaignHeroModel` | required |
| `onClick` | `() -> Unit` | required |
| `scrollProgress` | `() -> Float` | required |
| `modifier` | `Modifier` | `Modifier` |
| `bottomInset` | `Dp` | `0.dp` |
| `topInset` | `Dp` | `0.dp` |
| `onSecondaryClick` | `() -> Unit` | `{}` |
| `onSecondaryBounds` | `(Rect) -> Unit` | `{}` |
| `onNaturalHeight` | `(Int) -> Unit` | `{}` |
| `page` | `Int` | `0` |
| `pages` | `Int` | `1` |

## KeelHeroPageDots

The carousel dots on the home screen: how many covers there are and which one you are on; the current one is a gold
pill. They are only seen: whoever cannot see the screen hears "1 of 2" in the hero (`hub.hero.*`).

| Parameter | Type | Default |
| --- | --- | --- |
| `page` | `Int` | required |
| `pages` | `Int` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelHeroGoldButton

The hero's main button: a gold pill.

| Parameter | Type | Default |
| --- | --- | --- |
| `label` | `String` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelHeroGlassButton

The hero's second button: a glass pill (white at 14 %) with white text.

| Parameter | Type | Default |
| --- | --- | --- |
| `label` | `String` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelHeroStats

The hero figures (Profile): little glass boxes with the value and what it is.

| Parameter | Type | Default |
| --- | --- | --- |
| `stats` | `List<dev.keel.foundation.designsystem.model.HeroStatModel>` | required |
| `modifier` | `Modifier` | `Modifier` |

## heroGradient

A cover's gradient: the one from its color family ([CampaignHeroModel.family]), the one from its motif's tone
([heroToneOf]) or the brand blue.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `CampaignHeroModel?` | required |

## KeelMedia

Draws a [MediaModel]. Today: a placeholder color with the art; for gif/video the art moves gently
to convey that it is animated media. Next step: image/gif with Coil 3 and video with a
player per platform, using media.url, without changing the caller.

| Parameter | Type | Default |
| --- | --- | --- |
| `media` | `MediaModel` | required |
| `modifier` | `Modifier` | `Modifier` |
