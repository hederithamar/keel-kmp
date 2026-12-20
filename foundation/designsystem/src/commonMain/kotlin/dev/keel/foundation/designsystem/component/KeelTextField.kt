package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.model.TextFieldModel
import dev.keel.foundation.designsystem.model.TextFieldType
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.designsystem.token.ComponentTokens

/**
 * DS text field. With type = Password it adds the show/hide button. [trailing] puts something on the right,
 * inside the field (e.g. a "Paste" action); it is not used with a password.
 */
@Composable
fun KeelTextField(
    model: TextFieldModel,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** With `imeDone`, when tapping "Done" on the keyboard (e.g. open what was typed). */
    onDone: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val tokens = ComponentTokens.textField(KeelTheme.colors)
    val isPassword = model.type == TextFieldType.Password
    var visible by rememberSaveable { mutableStateOf(false) }
    // With its cursor: on iOS, text coming back late from the ViewModel made typing go backwards (see SyncedText).
    val text = rememberSyncedText(model.value, onValueChange)

    OutlinedTextField(
        value = text.field,
        onValueChange = text::update,
        label = { Text(model.label) },
        isError = model.error != null,
        supportingText = model.error?.let { { Text(it) } },
        singleLine = !model.multiline,
        minLines = if (model.multiline) 3 else 1,
        maxLines = if (model.multiline) 8 else 1,
        enabled = model.enabled,
        shape = RoundedCornerShape(KeelTheme.shapes.medium.dp),
        visualTransformation = if (isPassword && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            keyboardType = when (model.type) {
                TextFieldType.Text -> KeyboardType.Text
                TextFieldType.Email -> KeyboardType.Email
                TextFieldType.Password -> KeyboardType.Password
                TextFieldType.Code -> KeyboardType.Ascii
                TextFieldType.Number -> KeyboardType.Number
            },
            capitalization = if (model.type == TextFieldType.Code) KeyboardCapitalization.Characters else KeyboardCapitalization.Unspecified,
            // Only free text is autocorrected: an email, a password or a code is not (iOS changed them).
            autoCorrectEnabled = model.type == TextFieldType.Text,
            imeAction = if (model.imeDone) ImeAction.Done else ImeAction.Next,
        ),
        keyboardActions = if (onDone != null) KeyboardActions(onDone = { onDone() }) else KeyboardActions.Default,
        trailingIcon = if (isPassword) {
            {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        imageVector = if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (visible) Texts.Design.hidePassword else Texts.Design.showPassword,
                    )
                }
            }
        } else {
            trailing
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = tokens.text.color,
            unfocusedTextColor = tokens.text.color,
            focusedBorderColor = tokens.focusedBorder.color,
            unfocusedBorderColor = tokens.border.color,
            focusedLabelColor = tokens.focusedBorder.color,
            unfocusedLabelColor = tokens.label.color,
            cursorColor = tokens.focusedBorder.color,
            errorBorderColor = tokens.error.color,
            errorLabelColor = tokens.error.color,
            errorSupportingTextColor = tokens.error.color,
            errorCursorColor = tokens.error.color,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}
