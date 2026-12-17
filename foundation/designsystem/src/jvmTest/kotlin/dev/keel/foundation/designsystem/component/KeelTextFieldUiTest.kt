package dev.keel.foundation.designsystem.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasImeAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.input.ImeAction
import dev.keel.foundation.designsystem.model.TextFieldModel
import dev.keel.foundation.designsystem.model.TextFieldType
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * KeelTextField is used by every form (login, notices, schedule, live, codes): a change here is tested here
 * and does not require reviewing again each feature that merely uses it.
 */
@OptIn(ExperimentalTestApi::class)
class KeelTextFieldUiTest {
    @Test
    fun typesAndReturnsTheValue() = runComposeUiTest {
        var value = ""
        setContent {
            KeelTheme {
                var text by remember { mutableStateOf("") }
                KeelTextField(TextFieldModel(label = "Email", value = text, type = TextFieldType.Email), onValueChange = { text = it; value = it },
                    modifier = Modifier.testTag("field"))
            }
        }
        onNodeWithTag("field").performTextInput("ann@example.com")
        assertEquals("ann@example.com", value)
    }

    @Test
    fun codeWithDoneFinishesAndCallsOnDone() = runComposeUiTest {
        var done = 0
        setContent {
            KeelTheme {
                KeelTextField(TextFieldModel(label = "Code", value = "ABCD1234", type = TextFieldType.Code, imeDone = true), onValueChange = {},
                    onDone = { done++ }, modifier = Modifier.testTag("code"))
            }
        }
        onNodeWithTag("code").assert(hasImeAction(ImeAction.Done)).performImeAction()
        assertEquals(1, done)
    }

    @Test
    fun withoutDoneMovesToNext() = runComposeUiTest {
        setContent {
            KeelTheme { KeelTextField(TextFieldModel(label = "Name", value = ""), onValueChange = {}, modifier = Modifier.testTag("name")) }
        }
        onNodeWithTag("name").assert(hasImeAction(ImeAction.Next))
    }
}
