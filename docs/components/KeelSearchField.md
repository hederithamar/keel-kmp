# KeelSearchField

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSearchField.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSearchField.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSearchField.kt)

Catalog sample "search" (Inputs), in light and in dark:

![search, light](../../foundation/designsystem/src/jvmTest/snapshots/search-light.png) ![search, dark](../../foundation/designsystem/src/jvmTest/snapshots/search-dark.png)

## KeelSearchField

The app's search field: everything that searches or filters uses this piece (Search, All, a directory,
choosing a branch). To type a piece of data (a title, a name) use
[KeelTextField].

- 44-high pill with a magnifier and a hint ([placeholder]) that goes away when typing; there is no floating label. For a screen
  reader the hint is the field's name, also with text.
- With text an × appears (comes in with `popIn`) and clears without losing focus. The "Search" key closes the keyboard and calls
  [onSearch].
- At rest it has a gray border that stands out from the background; when touched it changes to the brand color with a short fade
  (`rememberSmooth`); without motion, it changes instantly.
- [onBrand]: goes over the brand blue ([KeelSearchScaffold]): taller, white and with the action in gold.
- [onSurface]: goes on top of something white (a sheet, a card) and fills with gray instead of white.
- [action]: an action of its own on the right, instead of a loose chip.
- [autoFocus]: the keyboard comes up on its own (Search).

| Parameter | Type | Default |
| --- | --- | --- |
| `value` | `String` | required |
| `onValueChange` | `(String) -> Unit` | required |
| `placeholder` | `String` | required |
| `modifier` | `Modifier` | `Modifier` |
| `onSurface` | `Boolean` | `false` |
| `onBrand` | `Boolean` | `false` |
| `autoFocus` | `Boolean` | `false` |
| `action` | `SearchFieldAction?` | `null` |
| `focusRequester` | `FocusRequester?` | `null` |
| `onFocus` | `(Boolean) -> Unit` | `{}` |
| `onSearch` | `() -> Unit` | `{}` |
