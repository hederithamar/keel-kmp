# KeelUnavailable

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelUnavailable.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelUnavailable.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelUnavailable.kt)

## rememberSectionLock

What is switched off that [action] would open (updates by itself), or null. To draw an entry point as "Unavailable".

| Parameter | Type | Default |
| --- | --- | --- |
| `action` | `String?` | required |

## KeelLockBadge

The small lock in the corner of a tile or next to a pill.

| Parameter | Type | Default |
| --- | --- | --- |
| `modifier` | `Modifier` | `Modifier` |
| `size` | `Dp` | `22.dp` |

## KeelUnavailableNote

On a card, in place of its button: "🔒 Unavailable" and the server's message.

| Parameter | Type | Default |
| --- | --- | --- |
| `lock` | `SectionLock` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelUnavailableSheet

The sheet when tapping something switched off: "{section} is not available right now", the message and "Got it".

| Parameter | Type | Default |
| --- | --- | --- |
| `lock` | `SectionLock` | required |
| `onDismiss` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
