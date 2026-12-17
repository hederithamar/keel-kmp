# KeelTextField

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelTextField.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelTextField.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelTextField.kt)

Catalog sample "fields" (Inputs), in light and in dark:

![fields, light](../../foundation/designsystem/src/jvmTest/snapshots/fields-light.png) ![fields, dark](../../foundation/designsystem/src/jvmTest/snapshots/fields-dark.png)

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
