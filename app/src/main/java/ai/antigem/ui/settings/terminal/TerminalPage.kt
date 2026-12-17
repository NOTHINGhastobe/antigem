package ai.antigem.ui.settings.terminal

import ai.antigem.data.preferences.AuthPreferences
import ai.antigem.i18n.L
import ai.antigem.theme.ThemeTerminal
import ai.antigem.ui.settings.*
import ai.antigem.ui.settings.components.*
import ai.antigem.ui.settings.search.SearchableSetting
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
internal fun TerminalPage(
    useSshTerminal: Boolean,
    sshHost: String,
    sshPort: Int,
    sshUser: String,
    ssh: SshDraft,
    terminalFontSize: Int,
    terminalCursorStyle: String,
    terminalBufferSize: Int,
    terminalTheme: String,
    onToggleUseSshTerminal: (Boolean) -> Unit,
    onSaveSshSettings: (String, Int, String, String) -> Unit,
    onSaveTerminalPreferences: (Int, String, Int, String) -> Unit,
    onOpenLocalTerminal: () -> Unit,
    chroot: Boolean?,
    open: (SettingsSection) -> Unit,
    onOpenRuntime: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { AuthPreferences(context) }
    val scope = rememberCoroutineScope()
    val remote = AuthPreferences.currentRemoteMode
    var font by rememberSaveable { mutableIntStateOf(terminalFontSize) }
    var cursor by rememberSaveable { mutableStateOf(terminalCursorStyle) }
    var buffer by rememberSaveable { mutableIntStateOf(terminalBufferSize) }
    fun persist() = onSaveTerminalPreferences(font, cursor, buffer, terminalTheme)
    var extraKeys by remember { mutableStateOf(false) }
    if (extraKeys && LocalSettingsPresented.current) ExtraKeysEditorDialog { extraKeys = false }

    ai.antigem.ui.settings.search.searchDependency(!useSshTerminal || remote,
        "settings.dialog.useTerminalViaSsh", L.settings.dialog.useTerminalViaSsh) {
        it in setOf("settings.dialog.sshHost", "common.port", "common.user", "settings.dialog.password",
            "settings.dialog.testSshConnection", "settings.dialog.saveSshSettings")
    }
    val buffers = listOf(1000, 5000, 10000, 20000, 50000).map {
        it to L.settings.shell.thousands(it / 1000)
    } + (100000 to L.settings.dialog.unlimited)
    SettingsForm(actions = if (useSshTerminal && !remote) ({
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = ssh::reset) { Text(L.common.cancel) }
            Box(Modifier.weight(1f)) {
                SearchableSetting(SettingsSection.TERMINAL, L.settings.dialog.saveSshSettings) {
                    Button(onClick = { ssh.save(onSaveSshSettings) }, enabled = ssh.valid) {
                        Text(L.settings.dialog.saveSshSettings)
                    }
                }
            }
        }
    }) else null) {
        part("connection", "switch", "settings.dialog.useTerminalViaSsh") {
            SettingsCardRow {
                SearchableSetting(SettingsSection.TERMINAL, L.settings.dialog.useTerminalViaSsh, keywords = "remote shell termux sshd") {
                    if (remote) {
                        val address = if (sshHost.isBlank()) "" else L.settings.shell.sshAddress(sshUser, sshHost, sshPort)
                        SettingsStatus(SettingsState.Ready, L.settings.dialog.terminalOnTheRemoteServer,
                            L.settings.dialog.remoteServerModeIsOnThe(address))
                    } else SettingsSwitch(L.settings.dialog.useTerminalViaSsh, useSshTerminal, onToggleUseSshTerminal,
                        hint = if (useSshTerminal) L.settings.dialog.directSshToTermuxSshdWithout
                        else L.settings.dialog.builtInChrootRootfsEnvironment)
                }
                if (!remote && !useSshTerminal) {
                    Text(L.settings.dialog.terminalTabsOpenAShellWhere, Modifier.padding(horizontal = 16.dp))
                    TextButton(onClick = onOpenRuntime) { Text(L.settings.dialog.whereAgentsRun) }
                }
            }
        }
        if (useSshTerminal && !remote) {
            part("ssh", "editor", "settings.dialog.sshHost", "common.port", "common.user", "settings.dialog.password",
                "settings.dialog.testSshConnection", "settings.dialog.saveSshSettings") {
                SshFields(ssh, scope)
            }
        }
        part("heading", "label", "settings.dialog.terminalCustomization") {
            SearchableSetting(SettingsSection.TERMINAL, L.settings.dialog.terminalCustomization, keywords = "appearance look style") {
                SettingsGroupLabel(L.settings.dialog.terminalCustomization)
            }
        }
        part("size", "slider", "settings.dialog.fontSize") {
            SettingsCardRow {
                SearchableSetting(SettingsSection.TERMINAL, L.settings.dialog.fontSize, keywords = "text zoom bigger smaller") {
                    Box(Modifier.padding(16.dp)) {
                        SettingsSlider(L.settings.dialog.fontSize, font.toFloat(), 10f..24f, 14,
                            { L.settings.shell.points(it.toInt()) }, { font = it.toInt(); persist() })
                    }
                }
            }
        }
        part("font", "link") {
            val colors = MaterialTheme.colorScheme
            SettingsRowGroup(listOf(SettingsRowItem(Icons.Outlined.TextFields, colors.primary,
                L.settings.dialog.terminalFont, L.settings.fonts.title) { open(SettingsSection.CUSTOM_FONTS) }),
                colors.surfaceContainer)
        }
        part("cursor", "choice", "settings.dialog.cursorStyle") {
            SettingsCardRow {
                SearchableSetting(SettingsSection.TERMINAL, L.settings.dialog.cursorStyle, keywords = "caret block underline bar") {
                    SettingsChoice(L.settings.dialog.cursorStyle, cursor, listOf(
                        "BLOCK" to L.settings.shell.blockCursor, "UNDERLINE" to L.settings.dialog.underline,
                        "BAR" to L.settings.shell.barCursor
                    )) { cursor = it; persist() }
                }
            }
        }
        part("buffer", "choice", "settings.dialog.scrollbackBuffer") {
            SettingsCardRow {
                SearchableSetting(SettingsSection.TERMINAL, L.settings.dialog.scrollbackBuffer, keywords = "history lines rows") {
                    SettingsChoice(L.settings.dialog.scrollbackBuffer, buffer.coerceAtMost(100000), buffers) {
                        buffer = it
                        persist()
                    }
                }
            }
        }
        part("pill", "switch", "settings.dialog.floatingSessionPill") {
            SettingsCardRow {
                SearchableSetting(SettingsSection.TERMINAL, L.settings.dialog.floatingSessionPill, hint = L.settings.dialog.theSessionNameAtTheTop, keywords = "tab name label") {
                    val enabled by prefs.terminalSessionPillEnabled.collectAsState(initial = null)
                    SettingsSwitch(L.settings.dialog.floatingSessionPill, enabled == true,
                        { scope.launch { prefs.saveTerminalSessionPillEnabled(it) } }, enabled != null,
                        if (enabled == null) L.common.loading else L.settings.dialog.theSessionNameAtTheTop)
                }
            }
        }
        part("theme", "switch", "settings.dialog.terminalUseAppTheme") {
            SettingsCardRow {
                SearchableSetting(SettingsSection.TERMINAL, L.settings.dialog.terminalUseAppTheme,
                    hint = L.settings.dialog.terminalUseAppThemeHint, keywords = "colors colours black termux original background palette") {
                    SettingsSwitch(L.settings.dialog.terminalUseAppTheme, ThemeTerminal.useAppTheme,
                        { ThemeTerminal.changeUseAppTheme(it) }, hint = L.settings.dialog.terminalUseAppThemeHint)
                }
            }
        }
        part("area", "choice", "settings.dialog.drawerSwipeArea") {
            SettingsCardRow {
                SearchableSetting(SettingsSection.TERMINAL, L.settings.dialog.drawerSwipeArea,
                    hint = L.settings.dialog.withGestureNavigationASwipeFrom, keywords = "gesture edge sessions back") {
                    val area by prefs.terminalDrawerSwipeArea.collectAsState(initial = null)
                    Column {
                        SettingsChoice(L.settings.dialog.drawerSwipeArea, area.orEmpty().uppercase(), listOf(
                            "TOP" to L.settings.dialog.top, "MIDDLE" to L.settings.dialog.middle,
                            "BOTTOM" to L.settings.dialog.bottom
                        )) { scope.launch { prefs.saveTerminalDrawerSwipeArea(it) } }
                        Text(L.settings.dialog.withGestureNavigationASwipeFrom,
                            Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        part("hint", "switch", "settings.dialog.showDrawerSwipeHint") {
            SettingsCardRow {
                SearchableSetting(SettingsSection.TERMINAL, L.settings.dialog.showDrawerSwipeHint,
                    hint = L.settings.dialog.showDrawerSwipeHintDesc, keywords = "gesture edge indicator bar marker") {
                    val show by prefs.terminalDrawerSwipeHint.collectAsState(initial = null)
                    SettingsSwitch(L.settings.dialog.showDrawerSwipeHint, show == true,
                        { scope.launch { prefs.saveTerminalDrawerSwipeHint(it) } }, show != null,
                        if (show == null) L.common.loading else L.settings.dialog.showDrawerSwipeHintDesc)
                }
            }
        }
        part("keys", "link", "settings.extraKeys.extraKeysAndShortcuts") {
            SettingsCardRow {
                SearchableSetting(SettingsSection.TERMINAL, L.settings.extraKeys.extraKeysAndShortcuts,
                    hint = L.settings.extraKeys.theKeysAboveTheKeyboardAnd, keywords = "keyboard ctrl esc toolbar") {
                    Column(Modifier.fillMaxWidth().clickable { extraKeys = true }.padding(16.dp)) {
                        Text(L.settings.extraKeys.extraKeysAndShortcuts)
                        Text(L.settings.extraKeys.theKeysAboveTheKeyboardAnd, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        part("input", "switch", "settings.dialog.characterBasedInput") {
            SettingsCardRow {
                SearchableSetting(SettingsSection.TERMINAL, L.settings.dialog.characterBasedInput,
                    hint = L.settings.dialog.forKeyboardsThatMisbehaveInThe, keywords = "keyboard ime typing") {
                    val chars by prefs.terminalCharBasedInput.collectAsState(initial = null)
                    SettingsSwitch(L.settings.dialog.characterBasedInput, chars == true,
                        { scope.launch { prefs.saveTerminalCharBasedInput(it) } }, chars != null,
                        if (chars == null) L.common.loading else L.settings.dialog.forKeyboardsThatMisbehaveInThe)
                }
            }
        }
        if (chroot != null) part("integration", "link") {
            ai.antigem.ui.settings.home.DirectoryLinks(
                if (chroot) SettingsSection.X11_DESKTOP to Icons.Outlined.DesktopWindows
                else SettingsSection.TERMUX_SUPPORT to Icons.Outlined.Cable, open = open)
        }
        part("launcher", "link") {
            ai.antigem.ui.settings.home.DirectoryLinks(SettingsSection.HOME_TERMINAL to Icons.Outlined.Terminal, open = open)
        }
        part("launch", "action", "settings.dialog.launchTerminalNow") {
            SearchableSetting(SettingsSection.TERMINAL, L.settings.dialog.launchTerminalNow) {
                Button(onClick = onOpenLocalTerminal, modifier = Modifier.fillMaxWidth()) {
                    Text(L.settings.dialog.launchTerminalNow)
                }
            }
        }
    }
}
