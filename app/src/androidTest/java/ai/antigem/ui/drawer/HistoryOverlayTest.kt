package ai.antigem.ui.drawer

import ai.antigem.domain.model.Conversation
import ai.antigem.i18n.L
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HistoryOverlayTest {
    @get:Rule val compose = createComposeRule()

    @Test fun searchReusesTheScrolledPositionThenRestoresItAfterFiltering() {
        lateinit var pane: HistoryPaneState
        val chats = List(80) { Conversation(id = "train-$it", title = "Station $it") }
        compose.setContent {
            MaterialTheme {
                pane = rememberHistoryPaneState()
                HistoryPane(pane, active = true, gesturesEnabled = true, history = {
                    ChatHistoryDrawer(
                        pane = pane, isOpen = pane.revealed, conversations = chats,
                        currentConversationId = null, agyEnabled = false, groupByWorkspace = false,
                        onSelectConversation = { error("Search opened a conversation") },
                        onNewChat = {}, onDeleteConversation = {}, onOpenSettings = {}
                    )
                }) {}
            }
        }
        compose.runOnIdle { pane.show() }
        compose.runOnIdle { pane.history.list.requestScrollToItem(30, 13) }
        fun position(state: HistoryListState) = with(state.list) {
            firstVisibleItemIndex to firstVisibleItemScrollOffset
        }
        val original = compose.runOnIdle { position(pane.history) }
        assertEquals(30 to 13, original)
        compose.onNodeWithContentDescription(L.drawer.chatHistoryDrawer.searchChats).performClick()
        val field = compose.onNode(hasSetTextAction()).assertIsFocused()
        compose.runOnIdle { assertEquals(original, position(requireNotNull(pane.search))) }
        field.performTextInput("tion 79")
        compose.onNodeWithText("Station 79").assertIsDisplayed()
        compose.runOnIdle { assertEquals(0 to 0, position(requireNotNull(pane.search))) }
        compose.onNodeWithContentDescription(L.common.close).performClick()
        field.assertDoesNotExist()
        compose.runOnIdle {
            assertTrue(pane.open)
            assertEquals(original, position(pane.history))
        }
    }

    @Test fun searchOnlyBecomesEditableWhenActivated() {
        lateinit var pane: HistoryPaneState
        val chats = listOf(Conversation(id = "sample", title = "Example chat"))
        compose.setContent {
            MaterialTheme {
                pane = rememberHistoryPaneState()
                HistoryPane(pane, active = true, gesturesEnabled = true, history = {
                    ChatHistoryDrawer(
                        pane = pane, isOpen = pane.revealed, conversations = chats, onOpenAccounts = {},
                        currentConversationId = null, agyEnabled = false, onSelectConversation = {},
                        onNewChat = {}, onDeleteConversation = {}, onOpenSettings = {}
                    )
                }) {}
            }
        }
        compose.runOnIdle { pane.show() }
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
        fun positions() = listOf(L.drawer.chatHistoryDrawer.miniApps, L.agents.accountsUi.accounts, "Example chat")
            .map { compose.onNodeWithText(it).fetchSemanticsNode().positionInRoot.y }
        val initial = positions()
        compose.onNodeWithContentDescription(L.drawer.chatHistoryDrawer.searchChats).performClick()
        compose.onNode(hasSetTextAction()).assertIsFocused()
        assertEquals(initial, positions())
        compose.onNode(hasSetTextAction()).performTextInput("Example")
        assertEquals(initial, positions())
        compose.onNodeWithContentDescription(L.drawer.chatHistoryDrawer.advancedSearch).assertExists()
        compose.runOnIdle { pane.close() }
        compose.runOnIdle { pane.show() }
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test fun materialSwipesOpenAndCloseHistory() {
        lateinit var pane: HistoryPaneState
        compose.setContent {
            MaterialTheme {
                pane = rememberHistoryPaneState()
                HistoryPane(pane, active = true, gesturesEnabled = true, history = {}) {}
            }
        }
        compose.onRoot().performTouchInput { swipeRight() }
        compose.runOnIdle { assertTrue(pane.drawer.isOpen) }
        compose.onRoot().performTouchInput { swipeLeft() }
        compose.runOnIdle { assertTrue(pane.drawer.isClosed) }
    }

    @Test fun phoneChatStaysFixed() = exerciseOverlay(360, LayoutDirection.Ltr)
    @Test fun wideRtlChatStaysFixed() = exerciseOverlay(900, LayoutDirection.Rtl)

    private fun exerciseOverlay(widthDp: Int, direction: LayoutDirection) {
        lateinit var pane: HistoryPaneState
        lateinit var chat: Pair<Offset, IntSize>
        lateinit var history: Pair<Offset, IntSize>
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    pane = rememberHistoryPaneState()
                    HistoryPane(
                        state = pane, active = true, gesturesEnabled = true,
                        modifier = Modifier.requiredWidth(widthDp.dp),
                        history = {
                            Box(Modifier.fillMaxSize().onGloballyPositioned { history = it.positionInRoot() to it.size })
                        }
                    ) {
                        Box(Modifier.fillMaxSize().onGloballyPositioned { chat = it.positionInRoot() to it.size })
                    }
                }
            }
        }
        val initial = compose.runOnIdle {
            assertFalse(pane.revealed)
            chat
        }
        compose.runOnUiThread { pane.show() }
        compose.runOnIdle {
            assertTrue(pane.drawer.isOpen)
            assertEquals(initial, chat)
            val start = if (direction == LayoutDirection.Ltr) 0 else chat.second.width - history.second.width
            assertEquals(chat.first.x + start, history.first.x, 1f)
            if (widthDp == 360) assertEquals(chat.second.width * .82f, history.second.width.toFloat(), 1f)
        }
        // A chat selection must still close immediately, even with the animation clock paused.
        compose.mainClock.autoAdvance = false
        try {
            compose.runOnUiThread { pane.closeForChat() }
            compose.runOnIdle { assertTrue(pane.drawer.isClosed) }
        } finally {
            compose.mainClock.autoAdvance = true
        }
        compose.runOnIdle { assertEquals(initial, chat) }
        compose.runOnUiThread { pane.show() }
        compose.runOnIdle { pane.close() }
        compose.runOnIdle { assertTrue(pane.drawer.isClosed) }
    }
}
