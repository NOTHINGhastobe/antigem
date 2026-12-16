package ai.antigem.ui.components

import ai.antigem.domain.model.AgentKind
import ai.antigem.domain.model.AiModel
import ai.antigem.domain.model.ThinkingPreference
import ai.antigem.i18n.L
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NewChatAgentPickerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun selectionReplacesDraftOnlyAfterPickerCloses() {
        var agent by mutableStateOf(AgentKind.CODEX)
        val switches = mutableListOf<AgentKind>()
        compose.setContent {
            MaterialTheme {
                ChatWindow(visible = true, pageVisible = false, conversation = agent.name, agent = agent) {
                    val host = LocalChatOverlays.current
                    CompactAgentPicker(
                        selected = agent,
                        agents = listOf(AgentKind.CODEX, AgentKind.CLAUDE),
                        statusColors = emptyMap(), statusLabels = emptyMap(), teamsSelected = false,
                        onSelect = {
                            assertTrue(host?.menu == null)
                            switches.add(it)
                            agent = it
                        },
                        onNewJarvisChat = null, onOpenTeams = null, modifier = Modifier
                    )
                }
            }
        }
        compose.onNodeWithText(AgentKind.CODEX.label()).performClick()
        val option = compose.onNodeWithText(AgentKind.CLAUDE.label()).assertIsDisplayed()
        compose.mainClock.autoAdvance = false
        try {
            option.performClick()
            compose.runOnIdle { assertTrue(switches.isEmpty()) }
        } finally {
            compose.mainClock.autoAdvance = true
        }
        compose.runOnIdle { assertEquals(listOf(AgentKind.CLAUDE), switches) }
        compose.onNodeWithText(AgentKind.CODEX.label()).assertDoesNotExist()
    }

    @Test
    fun expandedDraftRetainsSelectionAndSeparateStopWhileOffline() {
        val text = (1..20).joinToString("\n") { "Line $it" }
        val selection = TextRange(3, 14)
        val draft = TextFieldState(text, selection)
        var expanded by mutableStateOf(false)
        var online by mutableStateOf(false)
        var stops = 0
        val sent = mutableListOf<String>()
        compose.setContent {
            MaterialTheme {
                ChatWindow(visible = true, pageVisible = false, conversation = "test", agent = AgentKind.CODEX) {
                    ChatInputBar(
                        selectedModel = AiModel("test", "Test"), agent = AgentKind.CODEX,
                        quota = null, thinkingPreference = ThinkingPreference(), textFieldState = draft,
                        onOpenModelSelector = {}, onOpenThinkingSelector = {},
                        isStreaming = true, isOnline = online,
                        onSendMessage = { sent.add(it) }, onStopStreaming = { stops++ },
                        expanded = expanded, onExpandedChange = { expanded = it }
                    )
                }
            }
        }
        compose.onNodeWithContentDescription(L.components.chatInputBar.expandTheTextBox).performClick()
        compose.onNodeWithContentDescription(L.common.stop).assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription(L.common.send).assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription(L.components.chatInputBar.shrinkTheTextBox).performClick()
        compose.runOnIdle {
            assertEquals(1, stops)
            assertTrue(sent.isEmpty())
            assertEquals(text, draft.text.toString())
            assertEquals(selection, draft.selection)
            online = true
        }
        compose.onNodeWithContentDescription(L.common.send).performClick()
        compose.runOnIdle { assertEquals(listOf(text), sent) }
    }

    @Test
    fun controlsStayInComposerAcrossStartupAndPickerChanges() {
        var notice by mutableStateOf("")
        var freshChat by mutableStateOf(true)
        var plan by mutableStateOf(false)
        var reasoning by mutableStateOf("Low")
        var selections = 0
        compose.setContent {
            MaterialTheme {
                ChatWindow(visible = true, pageVisible = false, conversation = "test", agent = AgentKind.CODEX) {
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
                            AgentControlMenu(AgentKind.CODEX) {
                                Toggle("Plan", Icons.Outlined.Lightbulb, plan) { plan = it }
                                Choice(
                                    "Reasoning", Icons.Outlined.Lightbulb, reasoning, Color.Gray,
                                    options = listOf("Low", "High"), selected = reasoning, label = { it }
                                ) { reasoning = it }
                                Action("Details", Icons.Outlined.Lightbulb) { selections++ }
                            }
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
        }
        val picker = compose.onNodeWithTag("agent-picker")
        val controls = compose.onNodeWithContentDescription("${AgentKind.CODEX.label()} · ${L.common.options}")
        val initial = picker.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val button = controls.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val editor = compose.onNode(hasSetTextAction())
        val draft = editor.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(initial.bottom <= draft.top)
        assertTrue(draft.bottom <= button.top)
        compose.onNodeWithText("Plan").assertDoesNotExist()
        for (message in listOf("Starting…", "Offline\nTap to retry", "")) {
            compose.runOnIdle { notice = message }
            assertEquals(initial, picker.assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
            assertEquals(button, controls.assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
            assertEquals(draft, editor.assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
        }
        compose.runOnIdle { freshChat = false }
        picker.assertDoesNotExist()
        assertEquals(button, controls.assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
        controls.performClick()
        compose.onNodeWithText("Plan").assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(plan) }
        compose.onNodeWithText("Reasoning").performClick()
        compose.onNodeWithText("Details").assertDoesNotExist()
        compose.onNodeWithText("High").assertIsDisplayed()
        compose.onNodeWithContentDescription(L.common.back).performClick()
        compose.runOnIdle { assertEquals("Low", reasoning) }
        compose.onNodeWithText("Reasoning").performClick()
        compose.onNodeWithText("High").performClick()
        compose.runOnIdle { assertEquals("High", reasoning) }
        controls.performClick()
        compose.onNodeWithText("Details").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, selections) }
        compose.onNodeWithText("Details").assertDoesNotExist()
        assertEquals(draft, editor.assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
    }
}
