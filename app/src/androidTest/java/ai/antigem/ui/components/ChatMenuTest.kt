package ai.antigem.ui.components

import ai.antigem.domain.model.AgentKind
import ai.antigem.domain.model.Conversation
import ai.antigem.i18n.L
import ai.antigem.ui.drawer.ChatHistoryDrawer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AppShortcut
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ChatMenuTest {
    @get:Rule val compose = createComposeRule()
    private val popup = SemanticsMatcher.keyIsDefined(SemanticsProperties.IsPopup)

    private fun assertMenuBesideRow(title: String, expectAbove: Boolean = false) {
        val row = compose.onNodeWithText(title).assertIsDisplayed().fetchSemanticsNode()
        val menu = compose.onNode(popup).assertIsDisplayed().fetchSemanticsNode()
        // A popup and the drawer have different window origins. Compare screen coordinates.
        compose.runOnIdle {
            val rowY = row.positionOnScreen.y
            val menuY = menu.positionOnScreen.y
            val above = menuY + menu.size.height <= rowY + 1f
            val below = menuY >= rowY + row.size.height - 1f
            assertTrue("The menu covered the pressed row", above || below)
            if (expectAbove) assertTrue(above)
        }
    }

    @Test
    fun singleShortcutReceivesOneTapThroughGlass() {
        var taps = 0
        compose.setContent {
            MaterialTheme {
                Box {
                    Text("Chat title")
                    ChatDropdownMenu(anchor = rememberChatAnchor(), expanded = true, onDismissRequest = {}) {
                        ChatMenuRow(L.common.addToHomeScreen, Icons.Outlined.AppShortcut) { taps++ }
                    }
                }
            }
        }
        compose.onNodeWithText(L.common.addToHomeScreen).assertIsDisplayed().performTouchInput { click() }
        compose.runOnIdle { assertEquals(1, taps) }
    }

    @Test
    fun agentAndProjectMenusFilterTheSameListWithoutOpeningAChat() {
        val chats = listOf(
            Conversation(id = "a", title = "Red", agent = AgentKind.CODEX, workspaceUri = "/one"),
            Conversation(id = "b", title = "Blue", agent = AgentKind.CLAUDE, workspaceUri = "/one"),
            Conversation(id = "c", title = "Green", agent = AgentKind.CODEX, workspaceUri = "/two")
        )
        var opened = false
        compose.setContent {
            MaterialTheme {
                ChatWindow(true, false, "filters", AgentKind.CODEX) {
                    ChatHistoryDrawer(conversations = chats, currentConversationId = null, agyEnabled = false,
                        onSelectConversation = { opened = true }, onNewChat = {},
                        onDeleteConversation = {}, onOpenSettings = {})
                }
            }
        }
        compose.onNodeWithText(L.drawer.chatHistoryDrawer.allChats).performClick()
        compose.onNodeWithText(L.common.codex).performClick()
        compose.onNodeWithText(L.common.allProjects).performClick()
        compose.onNodeWithText("one").performClick()
        compose.onNodeWithText("Red").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Blue").assertDoesNotExist()
        compose.onNodeWithText("Green").assertDoesNotExist()
        compose.runOnIdle { assertFalse(opened) }
    }

    @Test
    fun longPressKeepsTheChatClosedAndDeleteRequiresConfirmation() {
        val chat = Conversation(title = "Menu test chat", agent = AgentKind.CODEX)
        var opened = false
        var deleted = false
        compose.setContent {
            MaterialTheme {
                ChatHistoryDrawer(
                    conversations = listOf(chat),
                    currentConversationId = null,
                    agyEnabled = false,
                    onSelectConversation = { opened = true },
                    onNewChat = {},
                    onDeleteConversation = { deleted = true },
                    onOpenSettings = {}
                )
            }
        }
        compose.onNodeWithText(chat.title).assertIsDisplayed().performTouchInput { longClick() }
        assertMenuBesideRow(chat.title)
        compose.onNodeWithText(L.drawer.chatHistoryDrawer.deleteConversation2)
            .performScrollTo().assertIsDisplayed().performTouchInput { click() }
        compose.onNodeWithText(L.drawer.chatHistoryDrawer.deleteConversation).assertIsDisplayed()
        compose.onNodeWithText(L.common.cancel).performTouchInput { click() }
        compose.onNodeWithText(chat.title).assertIsDisplayed()
        compose.runOnIdle {
            assertFalse(opened)
            assertFalse(deleted)
        }
    }

    @Test
    fun nearBottomLongMenuOpensAboveAndScrollsToLastAction() {
        var tapped = false
        compose.setContent {
            MaterialTheme {
                Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.BottomStart) {
                    Box(Modifier.fillMaxWidth()) {
                        Text("Last session")
                        ChatContextMenu(
                            anchor = rememberChatAnchor(), expanded = true, title = "Last session",
                            agentLabel = "Agent", icon = {}, onDismiss = {}
                        ) {
                            repeat(30) { index ->
                                ChatMenuRow("Action $index", Icons.Outlined.AppShortcut) { tapped = index == 29 }
                            }
                        }
                    }
                }
            }
        }
        assertMenuBesideRow("Last session", expectAbove = true)
        compose.onNodeWithText("Action 29").performScrollTo().assertIsDisplayed().performTouchInput { click() }
        compose.runOnIdle { assertTrue(tapped) }
    }
}
