# KeelAppIcon

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelAppIcon.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelAppIcon.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelAppIcon.kt)

## KeelAppIcon

The icon of an app destination in launcher-style grids ("All"): a rounded square with a diagonal gradient of the
destination's color (light at the top left, dark at the bottom right) and its line icon in white. The color comes
from [icon] ([DestinationColors]: the same destination looks the same in every section) or from [background] if the
server sends it (a vertical's identity).

The colors are each destination's identity (like those of a logo), not theme roles: that is why they live here and
not in `KeelColors`, and they look the same in light and dark mode (the icon is white on all of them).

| Parameter | Type | Default |
| --- | --- | --- |
| `icon` | `String?` | required |
| `modifier` | `Modifier` | `Modifier` |
| `background` | `Color?` | `null` |
| `size` | `Dp` | `56.dp` |
