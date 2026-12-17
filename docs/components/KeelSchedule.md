# KeelSchedule

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSchedule.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSchedule.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSchedule.kt)

## KeelDateBlock

A date as a block: on top the day of the week ([weekday], "SAT") and below the number or the time ([day], "28" or
"11:00"). In the brand blue; with [onBrand] (over the blue card), in the gold accent so it stands out.

| Parameter | Type | Default |
| --- | --- | --- |
| `weekday` | `String` | required |
| `day` | `String` | required |
| `modifier` | `Modifier` | `Modifier` |
| `onBrand` | `Boolean` | `false` |

## KeelDayCell

A day to pick in a row of dates (56 wide): the day of the week, the number and, if [marked] (it already has
something, e.g. a program), an accent dot below. The chosen one ([selected]) is filled in `actionPrimary`. It
shrinks a little when tapped.

| Parameter | Type | Default |
| --- | --- | --- |
| `weekday` | `String` | required |
| `day` | `String` | required |
| `selected` | `Boolean` | required |
| `marked` | `Boolean` | required |
| `onClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |

## KeelTimelineRow

A row of a timeline (an event's order): on the left the rail with the line and a dot with a border in
[dotColor] (`textSecondary` if null), centered with the content; on the right, [content]. Without the segment above
on the first ([isFirst]) or the one below on the last ([isLast]), so the line starts and ends at a dot. The
line is as tall as the content.

| Parameter | Type | Default |
| --- | --- | --- |
| `dotColor` | `Color?` | required |
| `isFirst` | `Boolean` | required |
| `isLast` | `Boolean` | required |
| `modifier` | `Modifier` | `Modifier` |
| `content` | `@Composable () -> Unit` | required |
