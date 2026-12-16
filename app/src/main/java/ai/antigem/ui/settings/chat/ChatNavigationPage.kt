package ai.antigem.ui.settings.chat

import ai.antigem.data.preferences.AuthPreferences
import ai.antigem.i18n.L
import ai.antigem.theme.ModernUi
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
        part("display", "choices", "settings.modern.title", "settings.modern.picker",
            "settings.modern.filterIcons", "settings.modern.markers") {
            SearchableSetting(SettingsSection.CHAT_NAVIGATION, L.settings.modern.title, keywords = "agent history sidebar") {
                SettingsGroupLabel(L.settings.modern.title)
            }
            SettingsCardRow {
                SearchableSetting(SettingsSection.CHAT_NAVIGATION, L.settings.modern.picker, keywords = "compact switch agents icon row") {
                    SettingsChoice(
                        L.settings.modern.picker, ModernUi.compact,
                        listOf(true to L.settings.modern.compact, false to L.settings.modern.row), ModernUi::useCompactPicker
                    )
                }
                SearchableSetting(SettingsSection.CHAT_NAVIGATION, L.settings.modern.filterIcons, keywords = "sidebar agent filters color monochrome black white grayscale logos") {
                    SettingsChoice(
                        L.settings.modern.filterIcons, ModernUi.monochromeFilters,
                        listOf(false to L.settings.modern.color, true to L.settings.modern.mono),
                        ModernUi::useMonochromeFilters
                    )
                }
                SearchableSetting(SettingsSection.CHAT_NAVIGATION, L.settings.modern.markers, keywords = "sessions drawer history logo icons names hide") {
                    SettingsChoice(
                        L.settings.modern.markers, ModernUi.marker,
                        listOf(
                            ModernUi.Marker.MONO to L.settings.modern.mono,
                            ModernUi.Marker.COLOR to L.settings.modern.color,
                            ModernUi.Marker.NAME to L.settings.modern.names,
                            ModernUi.Marker.HIDDEN to L.settings.modern.hidden
                        ), ModernUi::chooseMarker
                    )
                }
            }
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
