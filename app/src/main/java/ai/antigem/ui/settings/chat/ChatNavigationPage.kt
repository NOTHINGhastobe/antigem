package ai.antigem.ui.settings.chat

import ai.antigem.data.preferences.AuthPreferences
import ai.antigem.i18n.L
import ai.antigem.ui.settings.*
import ai.antigem.ui.settings.components.*
import ai.antigem.ui.settings.home.DirectoryLinks
import ai.antigem.ui.settings.search.SearchableSetting
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

@Composable
internal fun ChatNavigationPage(
    cardBg: Color,
    cardBorder: BorderStroke,
    open: (SettingsSection) -> Unit,
    chatHeaderItems: List<String>,
    onSetChatHeaderItems: (List<String>) -> Unit,
    groupAgentSteps: Boolean,
    onToggleGroupAgentSteps: (Boolean) -> Unit,
    groupStepsMin: Int,
    onSetGroupStepsMin: (Int) -> Unit,
    showMessageStats: Boolean,
    onToggleShowMessageStats: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val linkPrefs = remember(context) { AuthPreferences(context) }
    val linkScope = rememberCoroutineScope()
    ai.antigem.ui.settings.search.searchDependency(!groupAgentSteps,
        "settings.dialog.groupAgentSteps", L.settings.dialog.groupAgentSteps) { it == "settings.dialog.foldAfterStepsInARow" }
    SettingsForm {
        part("navigation", "links") {
            DirectoryLinks(
                SettingsSection.FLOATING_PILLS to Icons.Outlined.Widgets,
                SettingsSection.MESSAGE_QUEUE to Icons.Outlined.Schedule,
                SettingsSection.STEM_RENDERING to Icons.Outlined.Science, open = open)
        }
        part("steps", "switch", "settings.dialog.groupAgentSteps", "settings.dialog.foldAfterStepsInARow") {
            SettingsCardRow(color = cardBg) {
                SearchableSetting(SettingsSection.CHAT_NAVIGATION, L.settings.dialog.groupAgentSteps,
                    hint = L.settings.dialog.runsOfThinkingAndToolCalls, keywords = "fold collapse tool calls pill", jarvis = "group_agent_steps") {
                    SettingsSwitch(L.settings.dialog.groupAgentSteps, groupAgentSteps, onToggleGroupAgentSteps,
                        hint = L.settings.dialog.runsOfThinkingAndToolCalls)
                }
                if (groupAgentSteps) {
                    SearchableSetting(SettingsSection.CHAT_NAVIGATION, L.settings.dialog.foldAfterStepsInARow,
                        keywords = "group agent minimum pill", jarvis = "group_steps_min") {
                        SettingsChoice(L.settings.dialog.foldAfterStepsInARow, groupStepsMin,
                            (0..6).map { it to L.settings.shell.minimumSteps(it) }, onSetGroupStepsMin)
                    }
                }
            }
        }
        part("stats", "switch", "settings.dialog.showMessageStats") {
            SettingsCardRow(color = cardBg) {
                SearchableSetting(SettingsSection.CHAT_NAVIGATION, L.settings.dialog.showMessageStats,
                    hint = L.settings.dialog.tokenCountsCachePercentageAndTime, keywords = "tokens usage time", jarvis = "show_message_stats") {
                    SettingsSwitch(L.settings.dialog.showMessageStats, showMessageStats, onToggleShowMessageStats,
                        hint = L.settings.dialog.tokenCountsCachePercentageAndTime)
                }
            }
        }
        part("cost", "switch", "settings.dialog.showReplyCost") {
            SettingsCardRow(color = cardBg) {
                SearchableSetting(SettingsSection.CHAT_NAVIGATION, L.settings.dialog.showReplyCost,
                    hint = L.settings.dialog.whatEachReplyCostWhenTheAgent, keywords = "price money dollars reply") {
                    SettingsSwitch(L.settings.dialog.showReplyCost, ai.antigem.data.preferences.ReplyCostSetting.show.homeValue(),
                        { ai.antigem.data.preferences.ReplyCostSetting.set(it) }, hint = L.settings.dialog.whatEachReplyCostWhenTheAgent)
                }
            }
        }
        part("jump", "navigation", "settings.dialog.jumpToBottomButton") {
            // Jump-to-bottom button: single compact row opening its customization dialog
            JumpButtonSettingRow(cardBg = cardBg, cardBorder = cardBorder)
        }
        part("header", "icons", "settings.dialog.chatHeaderIcons") {
            // Chat Header Icons Card: shortcut buttons in the chat's top bar, next to the project
            ChatHeaderIconsCard(
                items = chatHeaderItems,
                cardBg = cardBg,
                cardBorder = cardBorder,
                onSetItems = onSetChatHeaderItems
            )
        }
        part("links", "choice", "settings.dialog.chatLinksOpenIn") {
            val mode by linkPrefs.chatLinkOpenMode.collectAsState(initial = null)
            SettingsCardRow(color = cardBg) {
                SearchableSetting(SettingsSection.CHAT_NAVIGATION, L.settings.dialog.chatLinksOpenIn,
                    hint = L.settings.dialog.chatLinksOpenInHint, keywords = "browser url localhost link default") {
                    SettingsChoice(L.settings.dialog.chatLinksOpenIn, mode.orEmpty().uppercase(), listOf(
                        "ASK" to L.settings.dialog.chatLinksAsk,
                        "IN_APP" to L.settings.dialog.chatLinksInApp,
                        "EXTERNAL" to L.settings.dialog.chatLinksExternal
                    )) { choice -> linkScope.launch { linkPrefs.saveChatLinkOpenMode(choice) } }
                }
            }
        }
    }
}
