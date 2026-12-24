# KeelSheet

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSheet.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSheet.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSheet.kt)

## KeelSheet

Sheet that rises from the bottom (on top of `ModalBottomSheet`), always fully open: the handle, the [title] in the theme's
serif and an "×" to close (without [title], only the handle), which lowers it animated before calling [onDismiss] (it also closes by swiping or
tapping outside). With [fullHeight] the content takes the whole height (a list to search: it can use `weight`); otherwise,
only what it needs (a few options). `surface` background; a list of `surface` cards asks for [containerColor] `background` so they stand out.

It is the app's only sheet: all rise the same, open fully and lower the same.
The exception is [peek] (a reference tapped in a text): it opens at half screen with the essentials and, when swiped up, takes
the whole height (the reader); its content must take the whole height ([fullHeight] is taken for granted). [onExpand] reports
when it goes from half screen to full height and back, so the content changes from glance to reader.
On large screens (600 or more) it opens as a window in the center, up to 480 wide (the peek one, already full).
[titleAction] goes next to the title, before the "×" (the reader's "Aa"). With [onTitleClick] the title is tappable and carries "▾"
("Center ▾" opens the sheet to switch branch).

Without a [title], [eyebrow] puts a short line in its place, next to the "×", for a sheet whose content has its own title.

| Parameter | Type | Default |
| --- | --- | --- |
| `onDismiss` | `() -> Unit` | required |
| `title` | `String?` | required |
| `modifier` | `Modifier` | `Modifier` |
| `fullHeight` | `Boolean` | `false` |
| `containerColor` | `Color` | `KeelTheme.colors.surface.color` |
| `peek` | `Boolean` | `false` |
| `onExpand` | `(expanded: Boolean) -> Unit` | `{}` |
| `titleAction` | `(@Composable () -> Unit)?` | `null` |
| `onTitleClick` | `(() -> Unit)?` | `null` |
| `eyebrow` | `String?` | `null` |
| `content` | `@Composable ColumnScope.() -> Unit` | required |

## KeelBottomActions

Fixed bar at the foot of a screen with its main action ([primary], e.g. "Save") and, if there is one, a secondary on
the left ([secondary], e.g. "Back") that takes a third of the width (at most 120). `surface` background and it respects
the system navigation bar.

| Parameter | Type | Default |
| --- | --- | --- |
| `primary` | `ButtonModel` | required |
| `onPrimary` | `() -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `secondary` | `ButtonModel?` | `null` |
| `onSecondary` | `() -> Unit` | `{}` |
