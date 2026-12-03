package com.hippo.ehviewer.ui.screen

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.ehviewer.core.i18n.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class NetworkSourceDialogTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun addSmbOpensEditor() = openEditor(webDav = false)

    @Test
    fun addWebDavOpensEditor() = openEditor(webDav = true)

    private fun openEditor(webDav: Boolean) {
        compose.setContent {
            MaterialTheme {
                var open by remember { mutableStateOf(false) }
                TextButton(onClick = { open = true }) { Text("Add source") }
                if (open) {
                    if (webDav) {
                        WebDavEditDialog(
                            state = WebDavEditorState(),
                            onDismiss = { open = false },
                            onSave = { _, _ -> },
                            onTest = { _, _, _ -> },
                            onDelete = null,
                        )
                    } else {
                        SmbEditDialog(
                            state = SmbEditorState(),
                            onDismiss = { open = false },
                            onSave = { _, _ -> },
                            onTest = { _, _, _ -> },
                            onDelete = {},
                        )
                    }
                }
            }
        }
        compose.onNodeWithText("Add source").performClick()
        val context = RuntimeEnvironment.getApplication()
        val title = context.getString(if (webDav) R.string.webdav_add else R.string.network_add_smb)
        compose.onNodeWithText(title).assertIsDisplayed()
        compose.onAllNodes(hasSetTextAction())[0].performTextInput("中文共享 #测试")
        compose.onNodeWithText(title).assertIsDisplayed()
        compose.onNodeWithText(context.getString(android.R.string.cancel)).performClick()
        compose.onNodeWithText(title).assertDoesNotExist()
        compose.onNodeWithText("Add source").performClick()
        compose.onNodeWithText(title).assertIsDisplayed()
    }
}
