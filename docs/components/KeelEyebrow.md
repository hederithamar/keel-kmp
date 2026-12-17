# KeelEyebrow

<!-- Generated from core/designsystem/src/commonMain/kotlin/dev/keel/core/designsystem/component/KeelEyebrow.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`core/designsystem/src/commonMain/kotlin/dev/keel/core/designsystem/component/KeelEyebrow.kt`](../../core/designsystem/src/commonMain/kotlin/dev/keel/core/designsystem/component/KeelEyebrow.kt)

Catalog sample "headers" (Content), in light and in dark:

![headers, light](../../core/designsystem/src/jvmTest/snapshots/headers-light.png) ![headers, dark](../../core/designsystem/src/jvmTest/snapshots/headers-dark.png)

## KeelEyebrow

Short line above a title: `eyebrow` style, in uppercase. By default it uses `textAccent`; over a brand
background, pass `brandAccent`.

| Parameter | Type | Default |
| --- | --- | --- |
| `text` | `String` | required |
| `modifier` | `Modifier` | `Modifier` |
| `color` | `Color` | `KeelTheme.colors.textAccent.color` |
