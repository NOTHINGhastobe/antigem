package ai.antigem.ui.settings

import ai.antigem.i18n.L
import ai.antigem.ui.components.toggleRowSemantics
import ai.antigem.domain.model.AgentKind
import ai.antigem.ui.agents.AgentStatusEntry
import ai.antigem.ui.settings.agents.AgentTarget
import ai.antigem.ui.settings.components.*
import ai.antigem.ui.settings.home.homeAccents
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight

internal val LocalToolStatuses = compositionLocalOf<List<AgentStatusEntry>> { emptyList() }
internal val LocalToolSetup = compositionLocalOf<((SettingsSection) -> Unit)?> { null }

// Freeze the project for this Settings visit, including a round trip through REA setup.
@Composable
internal fun toolProject(): String? = rememberSaveable {
    ai.antigem.data.daemon.IdeDaemonManager.activeProject.value?.path?.removePrefix("file://").orEmpty()
}.takeIf { it.isNotBlank() }

@Composable
internal fun ToolTarget(agent: AgentKind, project: String? = toolProject()) {
    val section = when (agent) {
        AgentKind.AGY -> SettingsSection.ANTIGRAVITY
        AgentKind.CLAUDE -> SettingsSection.CLAUDE
        AgentKind.CODEX -> SettingsSection.CODEX
        AgentKind.DSH -> SettingsSection.DSH
        AgentKind.OPENCODE -> SettingsSection.OPENCODE
        else -> return
    }
    val status = LocalToolStatuses.current.firstOrNull { it.agent == agent }
    Column(Modifier.fillMaxWidth()) {
        AgentTarget(section.title)
        if (project != null) Text(L.settings.extensions.currentProject(project), style = MaterialTheme.typography.bodySmall)
        if (status != null) Text(status.label, style = MaterialTheme.typography.bodyMedium,
            color = if (status.isReady || status.pending) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error)
    }
}

/** Each backend supplies the operations and the supported presets. Only presentation is shared. */
@Composable
internal fun <T> McpPresets(
    items: List<T>,
    icon: (T) -> ImageVector,
    label: String,
    modifier: Modifier,
    row: @Composable (T) -> Unit
) {
    val target = ai.antigem.ui.settings.search.LocalSettingsSearchNav.current?.target?.row
    var expanded by rememberSaveable { mutableStateOf(target != null && !target.startsWith("mcp:") && target !in setOf(
        "settings.dialog.testRefresh", "settings.dialog.addServer", "settings.dialog.browseMcpCatalogMarketplace1Click")) }
    TextButton(onClick = { expanded = !expanded }, modifier = modifier.fillMaxWidth()) {
        Text(label, Modifier.weight(1f), fontSize = 16.sp)
        Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
            if (expanded) L.common.hide else L.common.show)
    }
    if (!expanded) return
    val groups = items.groupBy {
        when (icon(it)) {
            Icons.Outlined.Extension, Icons.Outlined.DeveloperMode, Icons.Outlined.Apps -> L.settings.extensions.appPlugins
            Icons.Outlined.Language, Icons.Outlined.Terminal, Icons.Outlined.PhoneAndroid,
            Icons.Outlined.NetworkCheck, Icons.Outlined.BugReport -> L.settings.extensions.device
            Icons.Outlined.Add, Icons.Outlined.Palette -> L.settings.extensions.services
            else -> L.settings.extensions.personalTools
        }
    }
    groups.forEach { (group, entries) ->
        Text(group, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        entries.forEachIndexed { index, preset ->
            if (index > 0) SettingsRule(40.dp)
            row(preset)
        }
    }
    val setup = LocalToolSetup.current
    if (setup != null) {
        Text(L.settings.agents.setup, style = MaterialTheme.typography.labelLarge)
        ai.antigem.ui.settings.home.DirectoryLinks(
            SettingsSection.ANDROID_AUTOMATION to Icons.Outlined.TouchApp,
            SettingsSection.NETWORK_INTERCEPTOR to Icons.Outlined.NetworkCheck,
            SettingsSection.JARVIS to Icons.Outlined.Mic,
            SettingsSection.WEBVIEW_EXTENSIONS to Icons.Outlined.Extension, open = setup
        )
    }
}

@Composable
internal fun McpPresetRow(
    tag: Modifier, name: String, subtitle: String, icon: ImageVector, added: Boolean,
    enabled: Boolean = true, addedLabel: String = L.settings.dialog.addedTapToEdit,
    onClick: () -> Unit
) {
    Row(tag.fillMaxWidth().settingsFocusRing().clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        .heightIn(min = 52.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Icon(icon, null, Modifier.size(24.dp), tint = homeAccents()[0])
        Column(Modifier.weight(1f)) {
            Text(name, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium)
            Text(if (added) addedLabel else subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (added) Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.primary)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PluginChoices(selected: Int, pick: (Int) -> Unit, titles: List<String>, tags: List<Modifier>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        titles.forEachIndexed { index, title ->
            FilterChip(selected == index, { pick(index) }, label = { Text(title) }, modifier = tags[index],
                leadingIcon = if (selected == index) {{ Icon(Icons.Outlined.Check, null) }} else null)
        }
    }
}


/** Keep management buttons outside the switch semantics and below long server names. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ConfiguredServer(
    name: String, local: Boolean, checked: Boolean, status: String, color: androidx.compose.ui.graphics.Color,
    address: String?, error: String?, changing: Boolean, enabled: Boolean, toggle: (Boolean) -> Unit,
    actions: @Composable () -> Unit
) {
    var details by rememberSaveable(name) { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().toggleRowSemantics(checked, toggle, enabled = enabled)
        .heightIn(min = 52.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium)
            Text(if (local) L.codex.mcp.localCommand else L.codex.mcp.remoteHttp,
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(status, style = MaterialTheme.typography.bodyMedium, color = color)
        }
        if (changing) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        else Switch(checked = checked, enabled = enabled, onCheckedChange = null)
    }
    FlowRow(Modifier.fillMaxWidth()) {
        if (!address.isNullOrBlank() || !error.isNullOrBlank()) {
            TextButton({ details = !details }) { Text(if (details) L.common.hide else L.common.details) }
        }
        actions()
    }
    if (details) {
        if (!address.isNullOrBlank()) Text(address, style = MaterialTheme.typography.bodySmall,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
        if (!error.isNullOrBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(8.dp))
    }
}
