package ai.antigem.ui.components

import ai.antigem.domain.model.AgentKind
import ai.antigem.domain.model.AiModel
import ai.antigem.domain.model.ThinkingPreference
import ai.antigem.ui.claude.ControlChip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NewChatAgentPickerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun pickerStaysAboveChipsAndDraftAsStartupAndErrorContentChanges() {
        var notice by mutableStateOf("")
        var freshChat by mutableStateOf(true)
        compose.setContent {
            MaterialTheme {
                Column(Modifier.fillMaxSize()) {
                    Text(
                        if (notice.isEmpty()) "New chat" else notice.repeat(60),
                        Modifier.weight(1f).verticalScroll(rememberScrollState())
                    )
                    if (notice.isNotEmpty()) Text(notice)
                    val selector: @Composable () -> Unit = {
                        AgentPicker(
                            selected = AgentKind.CODEX,
                            agents = listOf(AgentKind.CODEX, AgentKind.CLAUDE),
                            onSelect = {},
                            modifier = Modifier.testTag("agent-picker")
                        )
                    }
                    AgentControls(picker = if (freshChat) selector else null) {
                        ControlChip("Plan", modifier = Modifier.testTag("control-chip"), onClick = {})
                    }
                    ChatInputBar(
                        selectedModel = AiModel("test", "Test"),
                        agent = AgentKind.CODEX,
                        quota = null,
                        thinkingPreference = ThinkingPreference(),
                        textFieldState = rememberTextFieldState(),
                        onOpenModelSelector = {},
                        onOpenThinkingSelector = {},
                        isStreaming = false,
                        isOnline = notice.isEmpty(),
                        onSendMessage = {},
                        onStopStreaming = {}
                    )
                }
            }
        }
        val picker = compose.onNodeWithTag("agent-picker")
        val chip = compose.onNodeWithTag("control-chip")
        val initial = picker.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val initialChip = chip.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val editor = compose.onNode(hasSetTextAction())
        val draft = editor.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(initial.bottom <= initialChip.top)
        assertTrue(initialChip.bottom <= draft.top)
        for (message in listOf("Starting…", "Offline\nTap to retry", "")) {
            compose.runOnIdle { notice = message }
            assertEquals(initial, picker.assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
            assertEquals(initialChip, chip.assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
            assertEquals(draft, editor.assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
        }
        compose.runOnIdle { freshChat = false }
        picker.assertDoesNotExist()
        assertEquals(initialChip, chip.assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
        assertEquals(draft, editor.assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
    }
}
