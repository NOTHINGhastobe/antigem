package ai.antigem.ui.settings

import ai.antigem.ui.chat.ChatViewModel
import ai.antigem.ui.settings.navigation.SettingsNavigation
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.Color

// Temporary bindings until 8.8–8.9. Keep manager state and operations out of the navigation host.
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

@Composable
internal fun LegacyCommandsPage(vm: ChatViewModel, bg: Color, border: BorderStroke, active: Boolean) {
    if (active && LocalSettingsReady.current) LaunchedEffect(vm) {
        if (!vm.isGlobalSettingsLoading.value && !vm.isProjectsLoading.value) vm.loadSecurityAndProjectSettings()
    }
    val sandbox = vm.commandSandboxEnabled.collectAsState(initial = null).value
    val reviewEdits = vm.requireApprovalForFileEdits.collectAsState(initial = null).value
    val approvalScope = vm.defaultApprovalScope.collectAsState(initial = null).value
    if (sandbox == null || reviewEdits == null || approvalScope == null) {
        LinearProgressIndicator()
        return
    }
    CommandsSubScreen(
        commandSandboxEnabled = sandbox,
        requireApprovalForFileEdits = reviewEdits,
        defaultApprovalScope = approvalScope,
        globalSecuritySettings = vm.globalSecuritySettings.collectAsState().value,
        globalSettingsError = vm.globalSettingsError.collectAsState().value,
        isGlobalSettingsLoading = vm.isGlobalSettingsLoading.collectAsState().value,
        projectsList = vm.projectsList.collectAsState().value,
        isProjectsLoading = vm.isProjectsLoading.collectAsState().value,
        cardBg = bg,
        cardBorder = border,
        onSetGlobalArtifactReviewMode = { vm.updateGlobalArtifactReviewMode(it) },
        onSetGlobalSecurityPreset = { auto, files -> vm.updateGlobalSecurityPreset(auto, files) },
        onSetGlobalCustomTerminalPolicy = { vm.updateGlobalCustomTerminalPolicy(it) },
        onSetGlobalCustomFileAccessPolicy = { vm.updateGlobalCustomFileAccessPolicy(it) },
        onSetGlobalTerminalSandbox = { vm.updateGlobalTerminalSandbox(it) },
        onSetProjectInheritGlobal = { vm.setProjectInheritGlobal(it) },
        onSetProjectPreset = { project, auto, files -> vm.updateProjectPreset(project, auto, files) },
        onRefreshSecurityAndProjects = { vm.loadSecurityAndProjectSettings() },
        onSetRequireApprovalForFileEdits = { vm.setRequireApprovalForFileEdits(it) },
        onSetDefaultApprovalScope = { vm.setDefaultApprovalScope(it) },
        onAddPermissionRule = { action, pattern, decision -> vm.addGlobalPermissionGrant(action, pattern, decision) },
        onRemovePermissionRule = { vm.removeGlobalPermissionGrant(it) },
        onChangePermissionRuleDecision = { rule, decision -> vm.changeGlobalPermissionGrantDecision(rule, decision) }
    )
}
