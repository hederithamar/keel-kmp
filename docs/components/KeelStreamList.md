# KeelStreamList

<!-- Generated from core/designsystem/src/commonMain/kotlin/dev/keel/core/designsystem/component/KeelStreamList.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`core/designsystem/src/commonMain/kotlin/dev/keel/core/designsystem/component/KeelStreamList.kt`](../../core/designsystem/src/commonMain/kotlin/dev/keel/core/designsystem/component/KeelStreamList.kt)

## KeelStreamList

Previous broadcasts (`stream_list` section): a card with one row per broadcast,
separated by a divider that starts after the thumbnail. Each row: thumbnail with play, title, the platforms'
marks with the day and duration, and the arrow; the whole row is tappable. They come in with [popIn].

| Parameter | Type | Default |
| --- | --- | --- |
| `items` | `List<StreamRowModel>` | required |
| `onAction` | `(String) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
