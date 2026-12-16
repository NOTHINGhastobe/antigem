package ai.antigem.ui.settings

import ai.antigem.data.pc.PcConnect
import ai.antigem.ui.chat.ChatViewModel
import ai.antigem.ui.settings.navigation.SettingsNavigation
import ai.antigem.ui.settings.navigation.SettingsRoute
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Composable
internal fun LegacyServersPage(
    vm: ChatViewModel,
    nav: SettingsNavigation,
    bg: Color,
    border: BorderStroke,
    onInstall: () -> Unit
) {
    if (PcConnect.active() != null) {
        ai.antigem.ui.pc.PcServersNotice(bg, border, onOpenConnectPc = { nav.open(SettingsSection.CONNECT_PC) })
        return
    }
    val hub = vm.agyHubUrl.collectAsState(initial = null).value
    val bridge = vm.agyBridgeHttpUrl.collectAsState(initial = null).value
    if (hub == null || bridge == null) {
        LoadingRuntimePreferences()
        return
    }
    ServersSubScreen(
        currentHubUrl = hub,
        currentBridgeUrl = bridge,
        isServerOnline = vm.isServerOnline.collectAsState().value == true,
        isBridgeOnline = vm.isBridgeOnline.collectAsState().value == true,
        cardBg = bg,
        cardBorder = border,
        onSaveServerUrls = vm::saveServerUrls,
        onInstallTermux = onInstall,
        onManageChroot = { nav.open(SettingsRoute.Ubuntu(it)) },
        onUnsavedChanged = { nav.serversUnsaved = it }
    )
}

@Composable
private fun LoadingRuntimePreferences() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

/** TerminalSubScreen seeds editable fields once. Never initialize those drafts with placeholder credentials. */
@Composable
internal fun LegacyTerminalPage(
    vm: ChatViewModel,
    bg: Color,
    border: BorderStroke,
    onOpenTerminal: () -> Unit,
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
    TerminalSubScreen(
        useSshTerminal = useSsh,
        sshHost = host,
        sshPort = port,
        sshUser = user,
        sshPass = pass,
        terminalFontSize = font,
        terminalCursorStyle = cursor,
        terminalBufferSize = buffer,
        terminalTheme = theme,
        cardBg = bg,
        cardBorder = border,
        onToggleUseSshTerminal = vm::setUseSshTerminal,
        onSaveSshSettings = vm::saveSshSettings,
        onSaveTerminalPreferences = vm::saveTerminalPreferences,
        onOpenLocalTerminal = onOpenTerminal,
        onOpenRuntime = onOpenRuntime
    )
}
