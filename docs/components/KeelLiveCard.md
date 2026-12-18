# KeelLiveCard

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelLiveCard.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelLiveCard.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelLiveCard.kt)

## KeelLiveCard

A live broadcast as an entry point: light card with a border; on top the red "LIVE" pill
and the time; in the middle the title; below the platforms and the "Watch now" button with ▶. It carries no
player: the whole card opens the Live screen. It reacts to touch ([pressScale]).

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `LiveCardModel` | required |
| `onClick` | `(() -> Unit)?` | required |
| `modifier` | `Modifier` | `Modifier` |

## LiveCta

The card's button: "▶ Watch now" (or "Manage"). Public so a project's own live banner or screen uses the same
button as the card.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `LiveCardModel` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelLivePill

The red "LIVE" pill with its dot (the Live screen also uses it).

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |
| `label` | `String` | `Texts.Design.live` |

## KeelPlatformMark

Each platform's mark with its official shape and colors (YouTube's and Facebook's identity, not design
system tokens). The shapes are from Simple Icons (CC0).

| Parameter | Type | Default |
| --- | --- | --- |
| `platform` | `String` | required |
| `modifier` | `Modifier` | `Modifier` |
| `height` | `Dp` | `13.dp` |
