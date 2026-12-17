package ai.antigem.ui.settings.chat

import ai.antigem.i18n.L
import ai.antigem.ui.settings.SettingsSection
import ai.antigem.ui.settings.search.searchableSetting
import ai.antigem.ui.components.chatSymbolVector
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.icon.MiuixIcons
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
    "fullscreen" -> Icons.Outlined.Fullscreen
    "minimize" -> Icons.Outlined.Minimize
    "telemetry" -> Icons.Outlined.Speed
    else -> Icons.Outlined.AddComment
}

internal fun shortcutLabel(itemId: String) = when (itemId) {
    "newchat" -> L.settings.dialog.newChat
    "ide" -> L.settings.dialog.ideCodeEditor
    "terminal" -> L.common.terminal
    "browser" -> L.settings.dialog.webBrowser
    "notes" -> L.common.notesToDos
    "files" -> L.settings.dialog.filesFileExplorer
    "run" -> L.settings.dialog.runBuildRunCommands
    "more" -> L.settings.dialog.chatMenuHeaderItem
    "minimize" -> L.chat.screen.minimizeToBubble
    "fullscreen" -> L.chat.screen.openFullScreen
    "telemetry" -> L.chat.screen.chatTelemetryTokens
    else -> itemId
}

@Composable
internal fun ChatHeaderIconsCard(items: List<String>, onSetItems: (List<String>) -> Unit) {
    val all = listOf("newchat", "ide", "terminal", "browser", "notes", "files", "run", "more")
    Column(Modifier.searchableSetting(SettingsSection.CHAT_HEADER, L.settings.dialog.chatHeaderIcons,
        hint = L.settings.dialog.shortcutButtonsInTheChatsTop, keywords = "top bar toolbar buttons shortcuts")) {
        ai.antigem.ui.settings.components.SettingsGroupLabel(L.settings.dialog.chatHeaderIcons)
        OrderGroups(items.filter { it in all }, all, false, onSetItems) { itemId ->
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
            OrderItem(shortcutLabel(itemId), headerShortcutIcon(itemId), target)
        }
    }
}
