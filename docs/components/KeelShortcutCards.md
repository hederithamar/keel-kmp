# KeelShortcutCards

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelShortcutCards.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelShortcutCards.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelShortcutCards.kt)

Catalog sample "locks" (State), in light and in dark:

![locks, light](../../foundation/designsystem/src/jvmTest/snapshots/locks-light.png) ![locks, dark](../../foundation/designsystem/src/jvmTest/snapshots/locks-dark.png)

## KeelShortcutCards

Shortcuts to what is used often, two by two (`shortcut_cards` section; e.g. the catalog and the orders). Each
card: the destination's icon on the left with its name and a piece of data; below, separated, the clock
of "go back to" with the label in the destination's color and the title of what you last opened. Tapping that row opens the
last item; the rest of the card, the destination. With nothing open, the row shows the hint and the card does not change
height. They come in with [popIn] and react to touch ([pressScale]).

| Parameter | Type | Default |
| --- | --- | --- |
| `items` | `List<ShortcutCardModel>` | required |
| `onAction` | `(String) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `lead` | `ShortcutLeadModel?` | `null` |
