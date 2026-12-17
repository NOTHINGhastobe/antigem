package ai.antigem.ui.settings

import ai.antigem.data.remote.McpDeviceId
import ai.antigem.domain.model.AgentKind
import ai.antigem.i18n.L
import ai.antigem.ui.components.toggleRowSemantics
import ai.antigem.ui.settings.agents.AgentCard
import ai.antigem.ui.settings.agents.AgentColumn
import ai.antigem.ui.settings.components.*
import ai.antigem.ui.settings.search.searchTarget
import ai.antigem.ui.settings.search.searchableSetting
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class McpPreset(
    val tag: Modifier,
    val name: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val spec: ai.antigem.domain.model.McpServerSpec?,
    /** Opens its own flow instead of the server editor (REA's tool group picker). */
    val onClick: (() -> Unit)? = null,
    val added: Boolean = false
)

@Composable
internal fun AntigravityMcp(
    mcpServers: List<ai.antigem.domain.model.McpServerState>,
    isLoading: Boolean,
    isRefreshing: Boolean = false,
    refreshingServerName: String? = null,
    errorMessage: String? = null,
    statusMessage: String? = null,
    onClearStatus: () -> Unit = {},
    onRefreshAll: () -> Unit,
    onRefreshServer: (String) -> Unit,
    onToggleServer: (String, Boolean) -> Unit,
    onSaveServer: (ai.antigem.domain.model.McpServerSpec, String?) -> Unit,
    onDeleteServer: (String) -> Unit,
    availableCascadePlugins: List<ai.antigem.data.remote.dto.AvailableCascadePluginDto> = emptyList(),
    isCascadePluginsLoading: Boolean = false,
    installingCascadePluginId: String? = null,
    onSearchCascadePlugins: (String) -> Unit = {},
    onInstallCascadePlugin: (ai.antigem.data.remote.dto.AvailableCascadePluginDto) -> Unit = {},
    onOpenRea: () -> Unit = {},
    onOpenReaGroups: () -> Unit = {}
) {
    var showDialog by remember { mutableStateOf(false) }
    val wantedServer = ai.antigem.ui.settings.search.LocalSettingsSearchNav.current?.target?.id
    ai.antigem.ui.settings.search.missingSearchItem(!isLoading && wantedServer?.startsWith("mcp:") == true &&
        mcpServers.none { "mcp:${it.name}" == wantedServer })
    var chooseWebViewExtension by rememberSaveable { mutableStateOf(false) }
    var showReaDialog by ai.antigem.ui.settings.rememberReaEditor()
    var showCascadeCatalogDialog by remember { mutableStateOf(false) }
    var serverToEdit by remember { mutableStateOf<ai.antigem.domain.model.McpServerSpec?>(null) }
    var serverToDelete by remember { mutableStateOf<String?>(null) }
    val deviceId = currentMcpDeviceId()
    if (LocalSettingsReady.current) LaunchedEffect(Unit) {
        if (mcpServers.isEmpty() && !isLoading && !isRefreshing) onRefreshAll()
    }
    AgentColumn {
        AgentCard {
            ToolTarget(AgentKind.AGY)
            Text(L.settings.dialog.globalConfigGeminiConfigMcpConfig, style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(L.claude.settings.configuredServersCount(mcpServers.size), Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onRefreshAll, enabled = !isLoading && !isRefreshing,
                    modifier = Modifier.searchableSetting(SettingsSection.MCP, L.settings.dialog.testRefresh,
                        keywords = "reload reconnect servers tools")) { Text(L.settings.dialog.testRefresh) }
            }
            if (isLoading || isRefreshing) LinearProgressIndicator(Modifier.fillMaxWidth())
            val notice = errorMessage ?: statusMessage
            if (!notice.isNullOrBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                Text(notice, Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                    color = if (errorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                TextButton(onClick = onClearStatus) { Text(L.common.dismiss) }
            }
            if (mcpServers.isEmpty() && !isLoading && !isRefreshing && errorMessage == null)
                Text(L.settings.dialog.noMcpServersConfigured)
            TextButton(onClick = { serverToEdit = null; showDialog = true },
                modifier = Modifier.fillMaxWidth().searchableSetting(SettingsSection.MCP, L.settings.dialog.addServer,
                    keywords = "custom stdio command cwd environment remote SSE headers JSON")) { Text(L.settings.dialog.addServer) }
        }
        mcpServers.forEach { server ->
            key(server.name) {
                val spec = server.spec
                val stale = McpDeviceId.needsUpdate(spec?.serverUrl, spec?.headers.orEmpty(), deviceId)
                val failed = !server.error.isNullOrBlank() || server.status.contains("ERROR", true) || stale
                val testing = isRefreshing && refreshingServerName == server.name
                val status = when {
                    !server.isEnabled -> L.common.disabled
                    testing -> L.settings.dialog.testing
                    failed -> L.common.failed
                    server.status.contains("RUNNING", true) || server.status.endsWith("_OK") || server.tools.isNotEmpty() -> L.common.ready
                    server.status.contains("START", true) -> L.common.connecting
                    else -> server.status.removePrefix("MCP_SERVER_STATUS_")
                }
                var expanded by rememberSaveable { mutableStateOf(wantedServer == "mcp:${server.name}") }
                Box(Modifier.searchTarget(SettingsSection.MCP, server.name, "mcp:${server.name}")) {
                    AgentCard {
                        Row(Modifier.fillMaxWidth().toggleRowSemantics(server.isEnabled,
                            { onToggleServer(server.name, it) }, enabled = !isLoading), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(server.name, style = MaterialTheme.typography.titleMedium)
                                Text(listOfNotNull(status, spec?.let { if (it.serverUrl.isBlank()) L.settings.dialog.stdio else L.settings.dialog.sse })
                                    .joinToString(" · "), color = if (failed && server.isEnabled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(L.settings.dialog.discoveredTools(server.tools.size), style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(checked = server.isEnabled, enabled = !isLoading, onCheckedChange = null)
                        }
                        if (stale) McpDeviceIdWarning()
                        TextButton({ expanded = !expanded }) { Text(if (expanded) L.common.hide else L.common.details) }
                        if (expanded) {
                            spec?.let {
                                Text(it.serverUrl.ifBlank { (listOf(it.command) + it.args).joinToString(" ") }, fontFamily = FontFamily.Monospace)
                                if (it.cwd.isNotBlank()) Text(L.settings.dialog.cwdCwd(it.cwd))
                                if (it.headers.isNotEmpty()) Text(L.settings.dialog.headersValue(it.headers.keys.joinToString(", ")))
                            }
                            server.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            server.tools.forEach { tool ->
                                SettingsRule(0.dp)
                                Text(tool.name, fontFamily = FontFamily.Monospace)
                                if (tool.description.isNotBlank()) Text(tool.description, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Row(Modifier.fillMaxWidth()) {
                            TextButton({ onRefreshServer(server.name) }, enabled = !isRefreshing && !isLoading, modifier = Modifier.weight(1f)) {
                                Text(if (testing) L.settings.dialog.testing else L.common.refresh)
                            }
                            TextButton({
                                serverToEdit = spec ?: ai.antigem.domain.model.McpServerSpec(serverName = server.name)
                                showDialog = true
                            }, Modifier.weight(1f)) { Text(L.common.edit) }
                            IconButton({ serverToDelete = server.name }, enabled = !isLoading) {
                                Icon(Icons.Outlined.Delete, L.common.remove, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
        AgentCard {
            TextButton(onClick = { showCascadeCatalogDialog = true }, modifier = Modifier.fillMaxWidth().searchableSetting(
                SettingsSection.MCP, L.settings.dialog.browseMcpCatalogMarketplace1Click, keywords = "store install servers"
            )) { Text(L.settings.dialog.browseMcpCatalogMarketplace1Click) }
            val deviceHeaders = mapOf(McpDeviceId.HEADER to deviceId)
            val extensionManager = remember { ai.antigem.ui.browser.BrowserExtensionManager.instance }
            if (chooseWebViewExtension) WebViewExtensionMcpPicker(onDismiss = { chooseWebViewExtension = false }) { extension ->
                serverToEdit = ai.antigem.domain.model.McpServerSpec(
                    serverName = extensionManager.mcpServerName(extension.id),
                    serverUrl = extensionManager.mcpUrl(extension.id),
                    headers = deviceHeaders
                )
                chooseWebViewExtension = false
                showDialog = true
            }
            val bridge = ai.antigem.data.remote.AndroidLocalBridgeServer
            val local = "http://127.0.0.1:${bridge.DEFAULT_PORT}"
            fun localSpec(name: String, path: String) =
                ai.antigem.domain.model.McpServerSpec(serverName = name, serverUrl = "$local$path", headers = deviceHeaders)
            // Already added (the plugin developer also under its old name): edit that one instead of adding a duplicate
            fun existing(spec: ai.antigem.domain.model.McpServerSpec) = mcpServers.firstOrNull {
                it.name == spec.serverName || (bridge.isDeveloperMcpName(spec.serverName) && bridge.isDeveloperMcpName(it.name))
            }
            // the Network Interceptor preset only while it is on (Settings → Network Interceptor)
            val netcapOn by ai.antigem.data.netcap.NetcapFeature.active.collectAsState()
            ai.antigem.ui.settings.search.searchDependency(!netcapOn, "settings.dialog.quickPresetsTemplates", L.settings.dialog.quickPresetsTemplates) { it == "netcap.preset.title" }
            val presets = listOfNotNull(
                // No spec: opens the picker for an installed plugin's own MCP
                McpPreset(Modifier.searchableSetting(SettingsSection.MCP, L.common.customPluginMcp),
                    L.common.customPluginMcp, L.common.pickAnInstalledPlugin, Icons.Outlined.Extension, null),
                McpPreset(Modifier.searchableSetting(SettingsSection.MCP, L.common.pluginDeveloper),
                    L.common.pluginDeveloper, L.settings.dialog.buildTestAntigemPlugins, Icons.Outlined.DeveloperMode,
                    localSpec(bridge.DEVELOPER_MCP_NAME, "/extension_developer")),
                McpPreset(Modifier.searchableSetting(SettingsSection.MCP, L.common.miniAppDeveloper),
                    L.common.miniAppDeveloper, L.settings.dialog.buildTestSignMiniApps, androidx.compose.material.icons.Icons.Outlined.Apps,
                    localSpec(bridge.MINI_APP_DEVELOPER_MCP_NAME, "/mini_app_developer")),
                McpPreset(Modifier.searchableSetting(SettingsSection.MCP, L.common.browser),
                    L.common.browser, L.common.controlTheInAppBrowser, Icons.Outlined.Language, localSpec("browser_mcp", "/browser")),
                McpPreset(Modifier.searchableSetting(SettingsSection.MCP, L.common.terminal),
                    L.common.terminal, L.settings.dialog.runCommandsInTheTerminal, Icons.Outlined.Terminal, localSpec("terminal_mcp", "/terminal")),
                McpPreset(Modifier.searchableSetting(SettingsSection.MCP, L.settings.dialog.android),
                    L.settings.dialog.android, L.settings.dialog.tapTypeReadThisPhone, Icons.Outlined.PhoneAndroid,
                    localSpec(bridge.ANDROID_AUTOMATION_MCP_NAME, "/android")),
                McpPreset(Modifier.searchableSetting(SettingsSection.MCP, L.netcap.preset.title),
                    L.netcap.preset.title, L.netcap.preset.subtitle, Icons.Outlined.NetworkCheck,
                    localSpec(bridge.NETWORK_MCP_NAME, "/network")).takeIf { netcapOn },
                McpPreset(Modifier.searchableSetting(SettingsSection.MCP, L.common.notesToDos),
                    L.common.notesToDos, L.settings.dialog.readEditYourNotes, Icons.Outlined.EditNote, localSpec(bridge.NOTES_MCP_NAME, "/notes")),
                McpPreset(Modifier.searchableSetting(SettingsSection.MCP, L.common.jarvis),
                    L.common.jarvis, L.settings.dialog.voiceControlOfThisApp, Icons.Outlined.RecordVoiceOver, localSpec(bridge.JARVIS_MCP_NAME, "/jarvis")),
                McpPreset(Modifier.searchableSetting(SettingsSection.MCP, L.common.theme),
                    L.common.theme, L.settings.dialog.createSwitchAppThemes, Icons.Outlined.Palette, localSpec(bridge.THEME_MCP_NAME, "/theme")),
                McpPreset(Modifier.searchableSetting(SettingsSection.MCP, L.common.language),
                    L.common.language, L.settings.dialog.translateTheAppAddLanguages, Icons.Outlined.Translate, localSpec(bridge.LANGUAGE_MCP_NAME, "/language")),
                McpPreset(Modifier.searchableSetting(SettingsSection.MCP, L.pets.packs.mcpTitle),
                    L.pets.packs.mcpTitle, L.pets.packs.mcpSub, Icons.Outlined.Pets, localSpec(bridge.PET_MCP_NAME, "/pet")),
                McpPreset(Modifier.searchableSetting(SettingsSection.MCP, L.common.stitch),
                    L.common.stitch, L.settings.dialog.googleStitchUiDesignApiKey, Icons.Outlined.Palette,
                    ai.antigem.domain.model.McpServerSpec(serverName = "stitch", serverUrl = "https://stitch.googleapis.com/mcp", headers = mapOf("X-Goog-Api-Key" to ""))),
                // REA runs in the terminal's proot-distro Ubuntu; the tile picks its tool groups
                McpPreset(Modifier.searchableSetting(SettingsSection.MCP, L.settings.extensions.rea),
                    L.settings.extensions.rea, L.settings.dialog.reverseEngineeringApkNative, Icons.Outlined.BugReport, null,
                    onClick = { showReaDialog = true },
                    added = mcpServers.any { it.spec?.serverUrl.isNullOrBlank() && ai.antigem.data.rea.ReaManager.isReaCommand(it.spec?.command) })
            ).filterNotNull()
            McpPresets(presets, { it.icon }, L.settings.dialog.quickPresetsTemplates,
                Modifier.searchableSetting(SettingsSection.MCP, L.settings.dialog.quickPresetsTemplates,
                    keywords = "browser terminal notes stitch built-in")) { p ->
                val found = p.spec?.let { existing(it) }
                McpPresetRow(p.tag, p.name, p.subtitle, p.icon, added = found != null || p.added) {
                    when {
                        p.onClick != null -> p.onClick.invoke()
                        p.spec == null -> chooseWebViewExtension = true
                        else -> { serverToEdit = found?.spec ?: p.spec; showDialog = true }
                    }
                }
            }
        }
    }
    if (!LocalSettingsPresented.current) return
    // Delete confirmation dialog
    if (serverToDelete != null) {
        val targetName = serverToDelete ?: ""
        AlertDialog(
            onDismissRequest = { serverToDelete = null },
            title = { Text(L.settings.dialog.removeMcpServer) },
            text = {
                Text(L.settings.dialog.areYouSureYouWantTo(targetName))
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteServer(targetName)
                        serverToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(L.common.remove, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { serverToDelete = null }) {
                    Text(L.common.cancel)
                }
            }
        )
    }

    // REA preset (the same in every agent's MCP settings): a stdio server running the rea-mcp launcher
    if (showReaDialog && !isLoading) {
        val reaServers = mcpServers.mapNotNull { srv ->
            srv.spec?.takeIf { it.serverUrl.isBlank() && ai.antigem.data.rea.ReaManager.isReaCommand(it.command) }?.let { srv.name to it }
        }.toMap()
        ReaServerDialog(
            agent = L.common.antigravity,
            existing = reaServers.mapValues { it.value.env },
            takenNames = mcpServers.map { it.name }.toSet(),
            canReplace = true,
            onDismiss = { showReaDialog = false },
            onSave = { name, env ->
                val base = reaServers[name] ?: ai.antigem.domain.model.McpServerSpec(serverName = name)
                onSaveServer(base.copy(serverName = name, command = ai.antigem.data.rea.ReaManager.LAUNCHER, args = emptyList(), env = env), null)
                showReaDialog = false
            },
            onOpenRea = onOpenRea,
            onOpenGroups = onOpenReaGroups
        )
    }

    // Add / Edit Dialog
    if (showDialog) {
        AddEditMcpServerDialog(
            initialSpec = serverToEdit,
            onDismiss = {
                showDialog = false
                serverToEdit = null
            },
            onSave = { spec, rawJson ->
                onSaveServer(spec, rawJson)
                showDialog = false
                serverToEdit = null
            }
        )
    }

    // Cascade Marketplace Dialog
    if (showCascadeCatalogDialog) {
        CascadeMcpCatalogDialog(
            availablePlugins = availableCascadePlugins,
            isLoading = isCascadePluginsLoading,
            installingPluginId = installingCascadePluginId,
            existingServers = mcpServers,
            onSearch = onSearchCascadePlugins,
            onInstallPlugin = onInstallCascadePlugin,
            onDismiss = { showCascadeCatalogDialog = false }
        )
    }
}

