# KeelSideNav

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSideNav.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSideNav.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSideNav.kt)

## KeelSideNav

The side bar for large screens: the brand on top, the hub's destinations
([items]: Home and the other segments) with the gold pill on the selected one and your avatar at the bottom. With
[extended] (desktop) it is 248 wide and each destination carries its name beside it; otherwise, 96 with the name below the icon.
It replaces the segments and the avatar of the top bar ([dev.keel.foundation.designsystem.layout.LocalSideNav]).

| Parameter | Type | Default |
| --- | --- | --- |
| `items` | `List<HubNavItemModel>` | required |
| `selectedId` | `String?` | required |
| `userName` | `String` | required |
| `onSelect` | `(HubNavItemModel) -> Unit` | required |
| `onProfileClick` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `extended` | `Boolean` | `false` |
| `profileSelected` | `Boolean` | `false` |
| `profileNews` | `Boolean` | `false` |
