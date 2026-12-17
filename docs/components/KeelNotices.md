# KeelNotices

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelNotices.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelNotices.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelNotices.kt)

## KeelNoticeStrip

A notice you have not opened yet, as a strip: accent on the left (gold; red if urgent), icon, who publishes it and
the title. Once opened it stops showing. With `dismissAction` (and [onDismiss]) it carries an "X" instead of the arrow:
that is how it is also used for hints that can be closed ("Are you near Center?").

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `NoticeStripModel` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `onDismiss` | `(() -> Unit)?` | `null` |

## KeelNoticeList

Notices in a list inside a card: icon (megaphone, or calendar if it is an event), title and
who publishes it. Unread ones carry a gold accent on the left and "New" in gold; urgent ones, in red.

| Parameter | Type | Default |
| --- | --- | --- |
| `items` | `List<NoticeStripModel>` | required |
| `onAction` | `(String) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
