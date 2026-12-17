# KeelTextField

<!-- Generated from core/designsystem/src/commonMain/kotlin/dev/keel/core/designsystem/component/KeelTextField.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`core/designsystem/src/commonMain/kotlin/dev/keel/core/designsystem/component/KeelTextField.kt`](../../core/designsystem/src/commonMain/kotlin/dev/keel/core/designsystem/component/KeelTextField.kt)

Catalog sample "fields" (Inputs), in light and in dark:

![fields, light](../../core/designsystem/src/jvmTest/snapshots/fields-light.png) ![fields, dark](../../core/designsystem/src/jvmTest/snapshots/fields-dark.png)

## KeelTextField

DS text field. With type = Password it adds the show/hide button. [trailing] puts something on the right,
inside the field (e.g. a "Paste" action); it is not used with a password.

| Parameter | Type | Default |
| --- | --- | --- |
| `model` | `TextFieldModel` | required |
| `onValueChange` | `(String) -> Unit` | required |
| `modifier` | `Modifier` | `Modifier` |
| `when tapping "Done" on the keyboard (e.g. open what was typed). */ onDone` | `(() -> Unit)?` | `null` |
| `trailing` | `(@Composable () -> Unit)?` | `null` |
