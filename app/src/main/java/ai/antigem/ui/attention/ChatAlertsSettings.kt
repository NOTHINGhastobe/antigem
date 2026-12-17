package ai.antigem.ui.attention

import ai.antigem.data.attention.AgentNotifier
import ai.antigem.i18n.L
import ai.antigem.ui.settings.SettingsSection
import ai.antigem.ui.settings.search.SearchableSetting
import ai.antigem.ui.settings.search.searchableSetting
import ai.antigem.ui.components.mergedIntoRow
import ai.antigem.ui.components.toggleRowSemantics
import android.app.NotificationManager
import android.content.Intent
import ai.antigem.ui.settings.components.SettingsGroupLabel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat

/** Settings → Notifications: notifications and the in-app banner when a chat needs you or finishes ([AgentNotifier]). */
@Composable
fun ChatAlertsSettings() {
    val context = LocalContext.current
    val on by AgentNotifier.notificationsOn.collectAsState()
    val needsYou by AgentNotifier.notifyNeedsYou.collectAsState()
    val finished by AgentNotifier.notifyFinished.collectAsState()
    val banner by AgentNotifier.inAppBanner.collectAsState()
    ai.antigem.ui.settings.search.searchDependency(!on, "attention.settings.chatNotifications",
        L.attention.settings.chatNotifications) { it.startsWith("attention.settings.") }
    val ready = ai.antigem.ui.settings.LocalSettingsReady.current
    val owner = LocalLifecycleOwner.current
    var resume by remember { mutableIntStateOf(0) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resume++
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val system by androidx.compose.runtime.produceState<AlertStatus?>(null, ready, on, resume) {
        if (ready && on) value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val manager = NotificationManagerCompat.from(context)
            fun channel(id: String): ChannelStatus? {
                if (Build.VERSION.SDK_INT < 26) return null
                val c = manager.getNotificationChannel(id) ?: return null
                return ChannelStatus(c.importance, c.sound != null)
            }
            AlertStatus(manager.areNotificationsEnabled(), channel(AgentNotifier.CH_NEEDS), channel(AgentNotifier.CH_DONE))
        }
    }
    val allowed = system?.allowed
    ai.antigem.ui.settings.search.missingSearchItem(on && allowed == true &&
        ai.antigem.ui.settings.search.LocalSettingsSearchNav.current?.target?.row == "attention.settings.notificationsOff")
    val openSystem = {
        val intent = if (Build.VERSION.SDK_INT >= 26) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(android.net.Uri.parse("package:" + context.packageName))
        }
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        Unit
    }
    Surface(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(),
        color = if (on && banner && needsYou) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(16.dp)) {
            Text(L.settings.personal.waiting, style = MaterialTheme.typography.titleMedium)
            Text(L.settings.eta.sampleProject + " · " + L.settings.eta.question, style = MaterialTheme.typography.bodyMedium)
        }
    }
    SettingsGroupLabel(L.settings.personal.events)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            SearchableSetting(SettingsSection.NOTIFICATIONS, L.attention.settings.chatNotifications, hint = L.attention.settings.chatNotificationsInfo, keywords = "alerts push notify") {
                AlertRow(L.attention.settings.chatNotifications, L.attention.settings.chatNotificationsInfo, on, AgentNotifier::setNotificationsOn)
            }
            if (on) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                if (allowed == false) {
                    SearchableSetting(SettingsSection.NOTIFICATIONS, L.attention.settings.notificationsOff) {
                        Text(
                        L.attention.settings.notificationsOff,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth().clickable(onClick = openSystem).padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
                SearchableSetting(SettingsSection.NOTIFICATIONS, L.attention.settings.needsYou, hint = L.attention.settings.needsYouInfo, keywords = "approval question alert") {
                    AlertRow(L.attention.settings.needsYou, L.attention.settings.needsYouInfo, needsYou, AgentNotifier::setNotifyNeedsYou)
                }
                SearchableSetting(SettingsSection.NOTIFICATIONS, L.attention.settings.finished, hint = L.attention.settings.finishedInfo, keywords = "done complete alert reply") {
                    AlertRow(L.attention.settings.finished, L.attention.settings.finishedInfo, finished, AgentNotifier::setNotifyFinished)
                }
                SettingsGroupLabel(L.settings.personal.presentation)
                SearchableSetting(SettingsSection.NOTIFICATIONS, L.attention.settings.banner, hint = L.attention.settings.bannerInfo, keywords = "in-app popup top notification") {
                    AlertRow(L.attention.settings.banner, L.attention.settings.bannerInfo, banner, AgentNotifier::setInAppBanner)
                }
                Column(
                    Modifier.searchableSetting(SettingsSection.NOTIFICATIONS, L.attention.settings.soundAndPopUp, hint = L.attention.settings.soundAndPopUpInfo, keywords = "ringtone notification channel android")
                        .fillMaxWidth().clickable(onClick = openSystem).padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(L.attention.settings.soundAndPopUp, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(L.attention.settings.soundAndPopUpInfo, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (allowed == true && Build.VERSION.SDK_INT >= 26) {
                        ChannelSummary(L.attention.settings.needsYou, system?.needs)
                        ChannelSummary(L.attention.settings.finished, system?.done)
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertRow(title: String, info: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.toggleRowSemantics(checked, onChange).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(info, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.mergedIntoRow())
    }
}

private data class ChannelStatus(val importance: Int, val sound: Boolean)
private data class AlertStatus(val allowed: Boolean, val needs: ChannelStatus?, val done: ChannelStatus?)

@Composable
private fun ChannelSummary(title: String, channel: ChannelStatus?) {
    val status = when {
        channel == null -> L.settings.personal.unknown
        channel.importance == NotificationManager.IMPORTANCE_NONE -> L.settings.personal.blocked
        !channel.sound || channel.importance < NotificationManager.IMPORTANCE_DEFAULT -> L.settings.personal.quiet
        else -> L.settings.personal.sound
    }
    val popup = if (channel != null && channel.importance >= NotificationManager.IMPORTANCE_HIGH)
        " · " + L.settings.personal.popup else ""
    Text("$title · $status$popup", Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodySmall)
}
