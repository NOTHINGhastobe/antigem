package ai.antigem.ui.components

import ai.antigem.domain.model.AgentKind
import ai.antigem.domain.model.AiModel
import ai.antigem.domain.model.QuotaWindowUi
import ai.antigem.domain.model.ThinkingPreference
import ai.antigem.i18n.L
import ai.antigem.ui.models.ModelPickerDropdown
import ai.antigem.ui.models.ModelPickerPanel
import ai.antigem.ui.models.ModelResults
import ai.antigem.ui.models.ModelUsage
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextRange
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ModelPickerDropdownTest {
    @get:Rule val compose = createComposeRule()

    @Test fun searchStaysSeparateFromTheDraftAndSelectionClosesOnce() {
        val draft = TextFieldState("Keep this draft", TextRange(2, 9))
        val choices = List(100) { "Option $it" }
        val picks = mutableListOf<String>()
        compose.setContent {
            MaterialTheme {
                ChatWindow(true, true, "model-picker", AgentKind.CODEX) {
                    var open by remember { mutableStateOf(false) }
                    ChatInputBar(
                        selectedModel = AiModel("test", "Test"), agent = AgentKind.CODEX,
                        quota = null, thinkingPreference = ThinkingPreference(), textFieldState = draft,
                        onOpenModelSelector = { open = true }, onOpenThinkingSelector = {},
                        isStreaming = false, onSendMessage = {}, onStopStreaming = {},
                        pickerVisible = open, modifier = Modifier.align(Alignment.BottomCenter)
                    )
                    ModelPickerDropdown(open, "Test", { open = false }) { dismiss ->
                        val search = rememberTextFieldState()
                        val query = search.text.toString()
                        val results = choices.filter { it.contains(query) }
                        ModelPickerPanel(AgentKind.CODEX, search, detail = null, hint = "Search test models") {
                            val usage = ModelUsage("Plan", listOf(
                                QuotaWindowUi("5h", .74f, countdown = "2h"),
                                QuotaWindowUi("7d", .26f, countdown = "4d")
                            ))
                            ModelResults(results.indexOf("Option 70"), query, "", null, usage) {
                                items(results, key = { it }) { label ->
                                    TextButton({ picks.add(label); dismiss() }, Modifier.fillMaxWidth()) {
                                        Text(label)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Test, ${L.components.chatInputBar.switchModel}").performClick()
        compose.onNodeWithText(L.components.a11y.quotaLeft("74%"), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText(L.components.a11y.quotaLeft("26%"), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText(L.common.thinking).assertDoesNotExist()
        val search = compose.onNodeWithContentDescription("Search test models")
        search.assertIsDisplayed().performTextInput("99")
        compose.onNodeWithText("Option 99").performScrollTo().assertIsDisplayed().performClick()
        search.assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(listOf("Option 99"), picks)
            assertEquals("Keep this draft", draft.text.toString())
            assertEquals(TextRange(2, 9), draft.selection)
        }
    }
}
