# KeelActionCards

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelActionCards.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelActionCards.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelActionCards.kt)

## KeelActionCard

An invitation to create something that does not exist yet ("Build this Saturday's program"): a circle with "+", the
title, the subtitle and the arrow, with a dotted border so it reads as a space to fill. It shrinks a little when
tapped.

| Parameter | Type | Default |
| --- | --- | --- |
| `title` | `String` | required |
| `subtitle` | `String?` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelMomentTile

A moment to add to a program (a talk, a break, an activity): the line icon ([icon], by [KeelIcons] name) in a gray
circle, the name and a hint. Thin border, and it shrinks a little when tapped.

| Parameter | Type | Default |
| --- | --- | --- |
| `icon` | `String` | required |
| `title` | `String` | required |
| `subtitle` | `String` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
