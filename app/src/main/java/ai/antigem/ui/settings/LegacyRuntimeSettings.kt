package ai.antigem.ui.settings

import androidx.compose.runtime.*
import ai.antigem.ui.chat.ChatViewModel
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
private fun LoadingRuntimePreferences() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

/** TerminalPage seeds editable fields once. Never initialize those drafts with placeholder credentials. */
@Composable
internal fun LegacyTerminalPage(
    vm: ChatViewModel,
    drafts: MutableMap<Long, ai.antigem.ui.settings.terminal.SshDraft>,
    visitId: Long,
    onOpenTerminal: () -> Unit,
    chroot: Boolean?,
    open: (SettingsSection) -> Unit,
    onOpenRuntime: () -> Unit
) {
    val useSsh = vm.useSshTerminal.collectAsState(initial = null).value
    val host = vm.termuxSshHost.collectAsState(initial = null).value
    val port = vm.termuxSshPort.collectAsState(initial = null).value
    val user = vm.termuxSshUser.collectAsState(initial = null).value
    val pass = vm.termuxSshPass.collectAsState(initial = null).value
    val font = vm.terminalFontSize.collectAsState(initial = null).value
    val cursor = vm.terminalCursorStyle.collectAsState(initial = null).value
    val buffer = vm.terminalBufferSize.collectAsState(initial = null).value
    val theme = vm.terminalTheme.collectAsState(initial = null).value
    if (useSsh == null || host == null || port == null || user == null || pass == null ||
        font == null || cursor == null || buffer == null || theme == null
    ) {
        LoadingRuntimePreferences()
        return
    }
    ai.antigem.ui.settings.terminal.TerminalPage(
        useSshTerminal = useSsh,
        sshHost = host,
        sshPort = port,
        sshUser = user,
        ssh = remember(visitId) {
            drafts.getOrPut(visitId) { ai.antigem.ui.settings.terminal.SshDraft(host, port, user, pass) }
        },
        terminalFontSize = font,
        terminalCursorStyle = cursor,
        terminalBufferSize = buffer,
        terminalTheme = theme,
        onToggleUseSshTerminal = vm::setUseSshTerminal,
        onSaveSshSettings = vm::saveSshSettings,
        onSaveTerminalPreferences = vm::saveTerminalPreferences,
        onOpenLocalTerminal = onOpenTerminal,
        chroot = chroot, open = open,
        onOpenRuntime = onOpenRuntime
    )
}
