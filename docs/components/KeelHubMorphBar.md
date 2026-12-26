# KeelHubMorphBar

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelHubMorphBar.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelHubMorphBar.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelHubMorphBar.kt)

Catalog sample "locks" (State), in light and in dark:

![locks, light](../../foundation/designsystem/src/jvmTest/snapshots/locks-light.png) ![locks, dark](../../foundation/designsystem/src/jvmTest/snapshots/locks-dark.png)

## KeelHubMorphBar

The hub bar that rearranges itself with scroll: with [progress] at 0, the title on top (with the bell and
your avatar) and the segments below, full width; at 1, a single row with the segments, the bell and your avatar.
In between, each piece moves from one place to the other following the finger: the title fades and rises,
the segments rise and narrow to make room for the bell and the avatar, which only drop to the segments'
row, and the bar's height shrinks. It is the same bar, not two swapped.

[overMedia] (0 to 1): how much the bar sits over the blue hero, for the title, the bell and the avatar;
[segmentsOverMedia], the same for the segments. In the compact row both go to 0 (the screen's colors).
[progress] is read at layout, not at composition: scrolling only moves pieces.

A destination with [HubNavItemModel.dock] is one more segment on top, with only its name; when scrolling down it leaves the
pill (which shrinks the others), shrinks to a circle next to the bell and its name fades while
its icon slides in. When scrolling back up, the reverse.

| Parameter | Type | Default |
| --- | --- | --- |
| `/** null` | `its place stays empty. */ title: String?` | required |
| `items` | `List<HubNavItemModel>` | required |
| `selectedId` | `String?` | required |
| `userName` | `String` | required |
| `the title carries "⌄" and can be tapped (e.g. to switch branch). */ onTitleClick` | `(() -> Unit)?` | required |
| `onSelect` | `(HubNavItemModel) -> Unit` | required |
| `onProfileClick` | `() -> Unit` | required |
| `progress` | `() -> Float` | required |
| `modifier` | `Modifier` | `Modifier` |
| `overMedia` | `Float` | `1f` |
| `segmentsOverMedia` | `Float` | `overMedia` |
| `onInboxClick` | `(() -> Unit)?` | `null` |
| `unread` | `Int` | `0` |
| `profileSelected` | `Boolean` | `false` |
| `inboxKey` | `String?` | `null` |
| `/** There is something new unseen` | `gold dot on your avatar. */ profileNews: Boolean` | `false` |
| `/** With the side navigation` | `opens Search from the bar. */ onSearchClick: (() -> Unit)?` | `null` |
