# KeelSearchScaffold

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSearchScaffold.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSearchScaffold.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelSearchScaffold.kt)

## KeelSearchScaffold

The cover of a section where the first thing is searching (a catalog, a directory): a brand-blue header
with the title and the large search field ([field], a [KeelSearchField] with `onBrand`), and the list on a sheet. When scrolling down, the
header shrinks following the finger and the search field **stays fixed** on top; with [searching] it shrinks on its own to make
room for the results.

[motif]: the section's motif ([HeroMotifs]) instead of the brand's sun; [action]: something at the top right (a
filter, a sort). Both fade out with the titles as it shrinks.

The list's first element is the header gap: [content] starts at index [SearchScaffoldFirstItem].
Each element sets its own side margin, so swipeable rows reach the edge; [spacing] separates them.
[overlay]: something on top of the list, below the header (the scroll index).

| Parameter | Type | Default |
| --- | --- | --- |
| `title` | `String` | required |
| `eyebrow` | `String` | required |
| `onBack` | `() -> Unit` | required |
| `searching` | `Boolean` | required |
| `field` | `@Composable () -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `listState` | `LazyListState` | `rememberLazyListState()` |
| `spacing` | `Dp` | `0.dp` |
| `motif` | `String?` | `null` |
| `action` | `(@Composable () -> Unit)?` | `null` |
| `overlay` | `@Composable (topInset: Dp) -> Unit` | `{}` |
| `snackbar` | `@Composable () -> Unit` | `{}` |
| `content` | `LazyListScope.() -> Unit` | required |
