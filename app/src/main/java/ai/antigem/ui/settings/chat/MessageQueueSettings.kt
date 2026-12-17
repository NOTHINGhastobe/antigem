package ai.antigem.ui.settings.chat

import ai.antigem.i18n.L
import ai.antigem.ui.settings.SettingsSection
import ai.antigem.ui.settings.components.SettingsSwitch
import ai.antigem.ui.settings.components.settingsScroll
import ai.antigem.ui.settings.search.SearchableSetting
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun MessageQueueSettings(manager: ai.antigem.data.agent.queue.MessageQueueManager) {
    val settings by manager.settings.collectAsState()
    ai.antigem.ui.settings.search.searchDependency(!settings.enabled, "queue.enable", L.queue.enable) {
        it.startsWith("queue.")
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxSize().settingsScroll(rememberScrollState()).padding(12.dp)
    ) {
        Column {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(L.settings.personal.running, color = MaterialTheme.colorScheme.primary)
                if (settings.enabled) {
                    Text(L.settings.eta.question, Modifier.align(Alignment.End))
                    Text(L.settings.personal.pending + " · " + if (settings.automatic) L.queue.seconds(settings.delaySeconds)
                        else L.queue.manual, style = MaterialTheme.typography.labelMedium)
                }
            }
            SearchableSetting(SettingsSection.MESSAGE_QUEUE, L.queue.enable, hint = L.queue.about, keywords = "pending follow ups queue prompts") {
                SettingsSwitch(L.queue.enable, settings.enabled, { manager.configure(settings.copy(enabled = it)) }, hint = L.queue.about)
            }
            if (settings.enabled) {
                SearchableSetting(SettingsSection.MESSAGE_QUEUE, L.queue.automatic, hint = L.queue.deliveryInfo, keywords = "manual queue delivery") {
                    SettingsSwitch(L.queue.automatic, settings.automatic, { manager.configure(settings.copy(automatic = it)) }, hint = L.queue.deliveryInfo)
                }
                SearchableSetting(SettingsSection.MESSAGE_QUEUE, L.queue.delay, keywords = "queue seconds automatic") {
                    var seconds by remember(settings.delaySeconds) { mutableStateOf(settings.delaySeconds) }
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(L.queue.delay, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text(L.queue.seconds(seconds), color = MaterialTheme.colorScheme.primary)
                        }
                        androidx.compose.material3.Slider(
                            enabled = settings.automatic,
                            value = seconds.toFloat(), valueRange = 0f..10f, steps = 9,
                            onValueChange = { seconds = kotlin.math.round(it).toInt() },
                            onValueChangeFinished = { manager.configure(settings.copy(delaySeconds = seconds)) }
                        )
                    }
                }
                if (!settings.automatic) Text(L.settings.personal.manual, Modifier.padding(horizontal = 14.dp),
                    style = MaterialTheme.typography.bodySmall)
                SearchableSetting(SettingsSection.MESSAGE_QUEUE, L.queue.persist, hint = L.queue.persistInfo, keywords = "queue save restore") {
                    SettingsSwitch(L.queue.persist, settings.persist, { manager.configure(settings.copy(persist = it)) }, hint = L.queue.persistInfo)
                }
                SearchableSetting(SettingsSection.MESSAGE_QUEUE, L.queue.pauseError, hint = L.queue.errorInfo, keywords = "queue failure") {
                    SettingsSwitch(L.queue.pauseError, settings.pauseOnError, { manager.configure(settings.copy(pauseOnError = it)) }, hint = L.queue.errorInfo)
                }
                SearchableSetting(SettingsSection.MESSAGE_QUEUE, L.queue.pauseStop, hint = L.queue.stopInfo, keywords = "queue cancel") {
                    SettingsSwitch(L.queue.pauseStop, settings.pauseOnStop, { manager.configure(settings.copy(pauseOnStop = it)) }, hint = L.queue.stopInfo)
                }
            }
        }
    }
}
