package ai.antigem.ui.settings.chat

import ai.antigem.i18n.L
import ai.antigem.ui.settings.SettingsSection
import ai.antigem.ui.settings.search.searchableSetting
import ai.antigem.ui.components.LocalTalkBackOn
import ai.antigem.ui.components.a11yMinTouchTarget
import ai.antigem.ui.components.chatSymbolVector
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.icon.MiuixIcons
import ai.antigem.ui.components.mergedIntoRow
import ai.antigem.ui.components.toggleRowSemantics
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import top.yukonga.miuix.kmp.icon.symbol.NewMessage
import top.yukonga.miuix.kmp.icon.symbol.More

/** Picks which shortcut icons the chat's top bar shows (none is fine) and their order, like the floating switcher. */
@Composable
internal fun headerShortcutIcon(itemId: String) = when (itemId) {
    "newchat" -> chatSymbolVector(MiuixIcons.Symbol.NewMessage)
    "ide" -> Icons.Outlined.Code
    "terminal" -> Icons.Outlined.Terminal
    "browser" -> Icons.Outlined.Language
    "notes" -> Icons.Outlined.EditNote
    "files" -> Icons.Outlined.FolderOpen
    "run" -> Icons.Outlined.PlayCircle
    "more" -> chatSymbolVector(MiuixIcons.Symbol.More)
    else -> Icons.Outlined.AddComment
}

@Composable
internal fun ChatHeaderIconsCard(
    items: List<String>,
    cardBg: Color,
    cardBorder: BorderStroke,
    onSetItems: (List<String>) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = cardBorder,
        modifier = Modifier.searchableSetting(
            SettingsSection.CHAT_HEADER, L.settings.dialog.chatHeaderIcons, hint = L.settings.dialog.shortcutButtonsInTheChatsTop,
            keywords = "top bar toolbar buttons shortcuts"
        ).fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = L.settings.dialog.chatHeaderIcons,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = L.settings.dialog.shortcutButtonsInTheChatsTop,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(10.dp))

            val allAvailable = listOf("newchat", "ide", "terminal", "browser", "notes", "files", "run", "more")
            val currentItems = items.filter { it in allAvailable }
            val displayedList = currentItems + allAvailable.filterNot { currentItems.contains(it) }

            displayedList.forEach { itemId ->
                val isEnabled = currentItems.contains(itemId)
                val itemLabel = when (itemId) {
                    "newchat" -> L.settings.dialog.newChat
                    "ide" -> L.settings.dialog.ideCodeEditor
                    "terminal" -> L.common.terminal
                    "browser" -> L.settings.dialog.webBrowser
                    "notes" -> L.common.notesToDos
                    "files" -> L.settings.dialog.filesFileExplorer
                    "run" -> L.settings.dialog.runBuildRunCommands
                    "more" -> L.settings.dialog.chatMenuHeaderItem
                    else -> itemId
                }
                val target = when (itemId) {
                    "newchat" -> Modifier.searchableSetting(SettingsSection.CHAT_HEADER, L.settings.dialog.newChat)
                    "ide" -> Modifier.searchableSetting(SettingsSection.CHAT_HEADER, L.settings.dialog.ideCodeEditor)
                    "terminal" -> Modifier.searchableSetting(SettingsSection.CHAT_HEADER, L.common.terminal)
                    "browser" -> Modifier.searchableSetting(SettingsSection.CHAT_HEADER, L.settings.dialog.webBrowser)
                    "notes" -> Modifier.searchableSetting(SettingsSection.CHAT_HEADER, L.common.notesToDos)
                    "files" -> Modifier.searchableSetting(SettingsSection.CHAT_HEADER, L.settings.dialog.filesFileExplorer)
                    "run" -> Modifier.searchableSetting(SettingsSection.CHAT_HEADER, L.settings.dialog.runBuildRunCommands)
                    "more" -> Modifier.searchableSetting(SettingsSection.CHAT_HEADER, L.settings.dialog.chatMenuHeaderItem)
                    else -> Modifier
                }
                val itemIcon = headerShortcutIcon(itemId)

                Surface(
                    modifier = target
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val onToggleShortcutItem: (Boolean) -> Unit = { checked ->
                            onSetItems(if (checked) currentItems + itemId else currentItems.filter { it != itemId })
                        }
                        Row(Modifier.weight(1f).toggleRowSemantics(isEnabled, onToggleShortcutItem, role = Role.Checkbox), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = isEnabled,
                                onCheckedChange = onToggleShortcutItem,
                                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.size(24.dp).mergedIntoRow()
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(itemIcon, contentDescription = null, tint = if (isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = itemLabel,
                                fontSize = 12.sp,
                                color = if (isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                            )
                        }

                        if (isEnabled) {
                            val index = currentItems.indexOf(itemId)
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            val copy = currentItems.toMutableList()
                                            copy[index] = copy[index - 1].also { copy[index - 1] = copy[index] }
                                            onSetItems(copy)
                                        }
                                    },
                                    enabled = index > 0,
                                    modifier = Modifier.a11yMinTouchTarget(LocalTalkBackOn.current).size(26.dp)
                                ) {
                                    Icon(Icons.Outlined.ExpandLess, contentDescription = L.settings.dialog.moveUp + " · " + itemLabel, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = {
                                        if (index < currentItems.size - 1) {
                                            val copy = currentItems.toMutableList()
                                            copy[index] = copy[index + 1].also { copy[index + 1] = copy[index] }
                                            onSetItems(copy)
                                        }
                                    },
                                    enabled = index < currentItems.size - 1,
                                    modifier = Modifier.a11yMinTouchTarget(LocalTalkBackOn.current).size(26.dp)
                                ) {
                                    Icon(Icons.Outlined.ExpandMore, contentDescription = L.settings.dialog.moveDown + " · " + itemLabel, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
