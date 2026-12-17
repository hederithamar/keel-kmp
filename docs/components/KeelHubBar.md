# KeelHubBar

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelHubBar.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelHubBar.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelHubBar.kt)

## KeelHubTopBar

The title on the left; the bell and your avatar on the right. [title] null: nothing goes on the left. With
[onTitleClick] the title carries "⌄" and can be tapped (e.g. to switch branch).

| Parameter | Type | Default |
| --- | --- | --- |
| `title` | `String?` | required |
| `userName` | `String` | required |
| `onTitleClick` | `(() -> Unit)?` | required |
| `onProfileClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `overMedia` | `Float` | `1f` |
| `onInboxClick` | `(() -> Unit)?` | `null` |
| `unread` | `Int` | `0` |
| `profileSelected` | `Boolean` | `false` |
| `/** The bell's action` | `the inbox grows from it (`keelSharedBounds`). */ inboxKey: String?` | `null` |
| `/** There is something new unseen` | `gold dot on your avatar. */ profileNews: Boolean` | `false` |
| `/** With the side navigation ([LocalSideNav])` | `the search goes in the center of this bar. */ onSearchClick: (() -> Unit)?` | `null` |

## KeelHubSegments

The hub's segments: the selected one's pill glides ([rememberGlide]). With none selected (Profile),
there is no pill. Over the hero, a glass track and the white pill; on the solid bar, the screen's colors.

| Parameter | Type | Default |
| --- | --- | --- |
| `items` | `List<HubNavItemModel>` | required |
| `selectedId` | `String?` | required |
| `onSelect` | `(HubNavItemModel) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `overMedia` | `Float` | `1f` |
| `/** false` | `without the glass track (drawn by [KeelHubMorphBar], which stretches it to the segment that is laid out separately). */ track: Boolean` | `true` |
