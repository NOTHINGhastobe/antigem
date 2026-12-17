package ai.antigem.ui.settings.chat

import ai.antigem.data.preferences.AuthPreferences
import ai.antigem.i18n.L
import ai.antigem.theme.ModernUi
import ai.antigem.ui.settings.*
import ai.antigem.ui.settings.components.*
import ai.antigem.ui.settings.SettingsSection.*
import ai.antigem.ui.components.AgentLogo
import ai.antigem.domain.model.AgentKind
import ai.antigem.data.preferences.ReplyCostSetting
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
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
    section: SettingsSection,
    chatHeaderItems: List<String>,
    onSetChatHeaderItems: (List<String>) -> Unit,
    groupAgentSteps: Boolean,
    onToggleGroupAgentSteps: (Boolean) -> Unit,
    groupStepsMin: Int,
    onSetGroupStepsMin: (Int) -> Unit,
    showMessageStats: Boolean,
    onToggleShowMessageStats: (Boolean) -> Unit
) {
    if (section == AGENT_STEPS) {
        ai.antigem.ui.settings.search.searchDependency(!groupAgentSteps,
            "settings.dialog.groupAgentSteps", L.settings.dialog.groupAgentSteps) { it == "settings.dialog.foldAfterStepsInARow" }
    }
    val cost = section == MESSAGE_DETAILS && ReplyCostSetting.show.homeValue()
    SettingsForm {
        if (section == MESSAGE_DETAILS) part("reply", "sample") {
            Sample {
                Text(L.settings.eta.answer)
                if (showMessageStats) Text(L.settings.personal.stats + if (cost) " · " + L.settings.personal.price else "",
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (section == AGENT_STEPS) part("actions", "sample") {
            Sample {
                val actions = listOf(L.settings.personal.read, L.settings.personal.find, L.settings.personal.write)
                if (groupAgentSteps && groupStepsMin <= actions.size) {
                    var expanded by remember { mutableStateOf(false) }
                    TextButton({ expanded = !expanded }) {
                        Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null)
                        Text(L.settings.personal.threeSteps)
                    }
                    if (expanded) actions.forEach { Text(it) }
                } else actions.forEach { Text(it) }
            }
        }
        if (section == CHAT_HEADER) part("picker", "choices", "settings.modern.picker") {
            Sample { HeaderSample(chatHeaderItems) }
            SettingsCardRow {
                SearchableSetting(SettingsSection.CHAT_HEADER, L.settings.modern.picker, keywords = "compact switch agents icon row") {
                    SettingsChoice(
                        L.settings.modern.picker, ModernUi.compact,
                        listOf(true to L.settings.modern.compact, false to L.settings.modern.row), ModernUi::useCompactPicker
                    )
                }
            }
        }
        if (section == CHAT_SIDEBAR) part("sidebar", "choices", "settings.modern.filterIcons", "settings.modern.markers") {
            Sample {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AgentLogo(AgentKind.CLAUDE, Modifier.size(20.dp), monochrome = ModernUi.monochromeFilters)
                    Text(CLAUDE.title, style = MaterialTheme.typography.labelMedium)
                }
                listOf(L.settings.personal.sampleTitle, L.settings.personal.sampleOther).forEach { title ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        when (ModernUi.marker) {
                            ModernUi.Marker.HIDDEN -> Unit
                            ModernUi.Marker.NAME -> Text(CLAUDE.title, style = MaterialTheme.typography.labelSmall)
                            ModernUi.Marker.MONO -> AgentLogo(AgentKind.CLAUDE, Modifier.size(14.dp), monochrome = true)
                            ModernUi.Marker.COLOR -> AgentLogo(AgentKind.CLAUDE, Modifier.size(17.dp))
                        }
                        Text(title, Modifier.weight(1f))
                    }
                }
            }
            SettingsCardRow {
                SearchableSetting(SettingsSection.CHAT_SIDEBAR, L.settings.modern.filterIcons, keywords = "sidebar agent filters color monochrome black white grayscale logos") {
                    SettingsChoice(
                        L.settings.modern.filterIcons, ModernUi.monochromeFilters,
                        listOf(false to L.settings.modern.color, true to L.settings.modern.mono),
                        ModernUi::useMonochromeFilters
                    )
                }
                SearchableSetting(SettingsSection.CHAT_SIDEBAR, L.settings.modern.markers, keywords = "sessions drawer history logo icons names hide") {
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
        if (section == AGENT_STEPS) part("steps", "switch", "settings.dialog.groupAgentSteps", "settings.dialog.foldAfterStepsInARow") {
            SettingsCardRow(color = cardBg) {
                SearchableSetting(SettingsSection.AGENT_STEPS, L.settings.dialog.groupAgentSteps,
                    hint = L.settings.dialog.runsOfThinkingAndToolCalls, keywords = "fold collapse tool calls pill", jarvis = "group_agent_steps") {
                    SettingsSwitch(L.settings.dialog.groupAgentSteps, groupAgentSteps, onToggleGroupAgentSteps,
                        hint = L.settings.dialog.runsOfThinkingAndToolCalls)
                }
                if (groupAgentSteps) {
                    SearchableSetting(SettingsSection.AGENT_STEPS, L.settings.dialog.foldAfterStepsInARow,
                        keywords = "group agent minimum pill", jarvis = "group_steps_min") {
                        SettingsChoice(L.settings.dialog.foldAfterStepsInARow, groupStepsMin,
                            (0..6).map { it to L.settings.shell.minimumSteps(it) }, onSetGroupStepsMin)
                    }
                }
            }
        }
        if (section == MESSAGE_DETAILS) part("stats", "switch", "settings.dialog.showMessageStats") {
            SettingsCardRow(color = cardBg) {
                SearchableSetting(SettingsSection.MESSAGE_DETAILS, L.settings.dialog.showMessageStats,
                    hint = L.settings.dialog.tokenCountsCachePercentageAndTime, keywords = "tokens usage time", jarvis = "show_message_stats") {
                    SettingsSwitch(L.settings.dialog.showMessageStats, showMessageStats, onToggleShowMessageStats,
                        hint = L.settings.dialog.tokenCountsCachePercentageAndTime)
                }
            }
        }
        if (section == MESSAGE_DETAILS) part("cost", "switch", "settings.dialog.showReplyCost") {
            SettingsCardRow(color = cardBg) {
                SearchableSetting(SettingsSection.MESSAGE_DETAILS, L.settings.dialog.showReplyCost,
                    hint = L.settings.dialog.whatEachReplyCostWhenTheAgent, keywords = "price money dollars reply") {
                    SettingsSwitch(L.settings.dialog.showReplyCost, cost,
                        ReplyCostSetting::set, enabled = showMessageStats,
                        hint = if (showMessageStats) L.settings.dialog.whatEachReplyCostWhenTheAgent else L.settings.personal.cost)
                }
            }
        }
        if (section == CHAT_HEADER) part("header", "icons", "settings.dialog.chatHeaderIcons",
            "settings.dialog.newChat", "settings.dialog.ideCodeEditor", "common.terminal", "settings.dialog.webBrowser",
            "common.notesToDos", "settings.dialog.filesFileExplorer", "settings.dialog.runBuildRunCommands",
            "settings.dialog.chatMenuHeaderItem") {
            // Chat Header Icons Card: shortcut buttons in the chat's top bar, next to the project
            ChatHeaderIconsCard(
                items = chatHeaderItems,
                cardBg = cardBg,
                cardBorder = cardBorder,
                onSetItems = onSetChatHeaderItems
            )
        }
        if (section == CHAT_LINKS) part("links", "choice", "settings.dialog.chatLinksOpenIn") {
            val context = LocalContext.current
            val linkPrefs = remember(context) { AuthPreferences(context) }
            val linkScope = rememberCoroutineScope()
            val mode by linkPrefs.chatLinkOpenMode.collectAsState(initial = null)
            Sample {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(when (mode?.uppercase()) {
                        "IN_APP" -> Icons.Outlined.Language
                        "EXTERNAL" -> Icons.Outlined.OpenInNew
                        else -> Icons.Outlined.HelpOutline
                    }, null)
                    Text("https://example.org", color = MaterialTheme.colorScheme.primary)
                }
            }
            SettingsCardRow(color = cardBg) {
                SearchableSetting(SettingsSection.CHAT_LINKS, L.settings.dialog.chatLinksOpenIn,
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

@Composable
private fun Sample(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
    Spacer(Modifier.height(SettingsGap))
}

@Composable
private fun HeaderSample(items: List<String>) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val capacity = ((maxWidth - 150.dp) / 32.dp).toInt().coerceAtLeast(1)
        val overflow = "more" in items || "newchat" !in items || items.size > capacity
        val direct = items.filterNot { it == "more" }.take(if (overflow) capacity - 1 else capacity)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Outlined.Menu, null)
            Column(Modifier.weight(1f)) {
                Text(L.settings.eta.sampleProject, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    AgentLogo(AgentKind.CLAUDE, Modifier.size(18.dp))
                    if (ModernUi.compact) Text(CLAUDE.title, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    else AgentLogo(AgentKind.CODEX, Modifier.size(18.dp))
                }
            }
            items.filter { it in direct || it == "more" }.forEach { Icon(headerShortcutIcon(it), null, Modifier.size(24.dp)) }
            if (overflow && "more" !in items) Icon(headerShortcutIcon("more"), null)
        }
    }
}
