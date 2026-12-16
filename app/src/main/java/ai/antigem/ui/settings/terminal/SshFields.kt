package ai.antigem.ui.settings.terminal

import ai.antigem.data.ssh.SshSessionManager
import ai.antigem.i18n.L
import ai.antigem.ui.settings.SettingsSection
import ai.antigem.ui.settings.components.*
import ai.antigem.ui.settings.search.SearchableSetting
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Visit memory only. Neither the password nor a test result belongs in a saved-state Bundle. */
internal class SshDraft(host: String, port: Int, user: String, password: String) {
    private class Values(val host: String, val port: String, val user: String, val password: String)
    private var saved = Values(host, port.toString(), user, password)
    var host by mutableStateOf(host)
    var port by mutableStateOf(port.toString())
    var user by mutableStateOf(user)
    var password by mutableStateOf(password)
    var testing by mutableStateOf(false)
    var message by mutableStateOf<String?>(null)
    var failed by mutableStateOf(false)
    private var revision = 0
    val valid get() = port.toIntOrNull()?.let { it in 1..65535 } == true
    fun edited() { revision++; message = null; failed = false }
    fun reset() {
        edited()
        host = saved.host
        port = saved.port
        user = saved.user
        password = saved.password
    }
    fun save(commit: (String, Int, String, String) -> Unit) {
        if (!valid) return
        commit(host.trim(), port.toInt(), user.trim(), password)
        saved = Values(host.trim(), port, user.trim(), password)
        reset()
        message = L.settings.dialog.sshSettingsSavedSuccessfully
    }
    fun test(scope: CoroutineScope) {
        if (!valid || testing) return
        val request = revision
        val target = Values(host.trim(), port, user.trim(), password)
        testing = true
        failed = false
        message = L.settings.dialog.testingSshConnectionToHoststate(host)
        scope.launch {
            try {
                val result = SshSessionManager.testConnection(host = target.host, port = target.port.toInt(),
                    user = target.user, pass = target.password)
                if (revision == request) {
                    failed = result.isFailure
                    message = if (failed) L.settings.shell.sshFailed(
                        result.exceptionOrNull()?.localizedMessage ?: L.settings.shell.refused
                    ) else L.settings.dialog.sshConnectionSuccessful
                }
            } finally { testing = false }
        }
    }
}

@Composable
internal fun SshFields(draft: SshDraft, scope: CoroutineScope) {
    SettingsCardRow {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SearchableSetting(SettingsSection.TERMINAL, L.settings.dialog.sshHost) {
                SettingsField(L.settings.dialog.sshHost, draft.host, Modifier.fillMaxWidth()) {
                    draft.host = it
                    draft.edited()
                }
            }
            SearchableSetting(SettingsSection.TERMINAL, L.common.port) {
                SettingsField(L.common.port, draft.port, Modifier.fillMaxWidth(), number = true,
                    error = if (draft.valid) null else L.settings.shell.portRange) {
                    draft.port = it
                    draft.edited()
                }
            }
            SearchableSetting(SettingsSection.TERMINAL, L.common.user) {
                SettingsField(L.common.user, draft.user, Modifier.fillMaxWidth()) {
                    draft.user = it
                    draft.edited()
                }
            }
            SearchableSetting(SettingsSection.TERMINAL, L.settings.dialog.password) {
                SettingsField(L.settings.dialog.password, draft.password, Modifier.fillMaxWidth(), secret = true) {
                    draft.password = it
                    draft.edited()
                }
            }
            draft.message?.let {
                SettingsStatus(when {
                    draft.testing -> SettingsState.Busy
                    draft.failed -> SettingsState.Failed
                    else -> SettingsState.Ready
                }, it)
            }
            SearchableSetting(SettingsSection.TERMINAL, L.settings.dialog.testSshConnection) {
                OutlinedButton({ draft.test(scope) }, Modifier.fillMaxWidth(), enabled = draft.valid && !draft.testing) {
                    Text(L.settings.dialog.testSshConnection)
                }
            }
        }
    }
}
