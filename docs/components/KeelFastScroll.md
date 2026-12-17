# KeelFastScroll

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelFastScroll.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelFastScroll.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelFastScroll.kt)

## KeelFastScroll

The edge handle for moving through a long, ordered list (a catalog of hundreds of rows): you drag it and a bubble says
where you are ([label]). It appears once the list has reached its [count] items, which start at [firstItem]. The screen
reader does not need it: it walks the list.

| Parameter | Type | Default |
| --- | --- | --- |
| `listState` | `LazyListState` | required |
| `firstItem` | `Int` | required |
| `count` | `Int` | required |
| `label` | `(Int) -> String` | required |
| `modifier` | `Modifier` | `Modifier` |
