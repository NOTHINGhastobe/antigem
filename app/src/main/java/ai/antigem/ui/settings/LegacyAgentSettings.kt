package ai.antigem.ui.settings

import ai.antigem.ui.chat.ChatViewModel
import ai.antigem.ui.settings.navigation.SettingsNavigation
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.Color

// Temporary bindings until 8.9. Keep manager state and operations out of the navigation host.
@Composable
internal fun LegacyMcpPage(vm: ChatViewModel, nav: SettingsNavigation, bg: Color, border: BorderStroke) {
    McpSubScreen(
        mcpServers = vm.mcpServers.collectAsState().value,
        isLoading = vm.isMcpLoading.collectAsState().value,
        isRefreshing = vm.isMcpRefreshing.collectAsState().value,
        refreshingServerName = vm.refreshingMcpServer.collectAsState().value,
        errorMessage = vm.mcpErrorMessage.collectAsState().value,
        statusMessage = vm.mcpStatusMessage.collectAsState().value,
        onClearStatus = { vm.clearMcpStatus() },
        cardBg = bg,
        cardBorder = border,
        onRefreshAll = { vm.refreshMcpServers() },
        onRefreshServer = { vm.refreshMcpServers(it) },
        onToggleServer = { name, enabled -> vm.toggleMcpServer(name, enabled) },
        onSaveServer = { spec, json -> vm.saveMcpServer(spec, json) },
        onDeleteServer = { vm.deleteMcpServer(it) },
        availableCascadePlugins = vm.availableCascadePlugins.collectAsState().value,
        isCascadePluginsLoading = vm.isCascadePluginsLoading.collectAsState().value,
        installingCascadePluginId = vm.installingCascadePluginId.collectAsState().value,
        onSearchCascadePlugins = { vm.loadAvailableCascadePlugins(it) },
        onInstallCascadePlugin = { vm.installCascadeMcpPlugin(it) },
        onOpenRea = { nav.open(SettingsSection.REA) },
        onOpenReaGroups = { nav.open(SettingsSection.REA_GROUPS) }
    )
}

@Composable
internal fun LegacySkillsPage(vm: ChatViewModel, bg: Color, border: BorderStroke) {
    SkillsAndPluginsSubScreen(
        skills = vm.allSkills.collectAsState().value,
        isSkillsLoading = vm.isSkillsLoading.collectAsState().value,
        skillsFilterScope = vm.skillsFilterScope.collectAsState().value,
        onSetSkillsFilterScope = { vm.setSkillsFilterScope(it) },
        onRefreshSkills = { vm.loadAllSkills() },
        installedPlugins = vm.installedPlugins.collectAsState().value,
        isInstalledPluginsLoading = vm.isInstalledPluginsLoading.collectAsState().value,
        onRefreshInstalledPlugins = { vm.loadAllInstalledPlugins() },
        googlePlugins = vm.googlePluginsCatalog.collectAsState().value,
        isGooglePluginsLoading = vm.isGooglePluginsLoading.collectAsState().value,
        installingGooglePluginId = vm.installingGooglePluginId.collectAsState().value,
        deletingPluginId = vm.deletingPluginId.collectAsState().value,
        onRefreshGooglePlugins = { vm.loadGooglePluginsCatalog() },
        onInstallGooglePlugin = { id, name -> vm.installGooglePlugin(id, name) },
        onDeletePlugin = { id, name -> vm.deleteInstalledPlugin(id, name) },
        statusMessage = vm.pluginActionStatusMessage.collectAsState().value,
        errorMessage = vm.pluginActionErrorMessage.collectAsState().value,
        onClearStatus = { vm.clearPluginActionStatus() },
        cardBg = bg,
        cardBorder = border
    )
}
