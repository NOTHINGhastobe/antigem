package ai.antigem.ui.settings.agents

import ai.antigem.data.context.GlobalContext
import ai.antigem.data.agent.local.LocalState
import ai.antigem.domain.model.AgentKind
import ai.antigem.i18n.L
import ai.antigem.ui.agents.AgentStatusEntry
import ai.antigem.ui.claude.ClaudeSettingsPage as Claude
import ai.antigem.ui.codex.CodexSettingsPage as Codex
import ai.antigem.ui.components.AgentLogo
import ai.antigem.ui.dsh.DshSettingsPage as Dsh
import ai.antigem.ui.opencode.OpenCodeSettingsPage as OpenCode
import ai.antigem.ui.settings.*
import ai.antigem.ui.settings.SettingsSection.*
import ai.antigem.ui.settings.components.*
import ai.antigem.ui.settings.home.homeAccents
import ai.antigem.ui.settings.navigation.SettingsRoute
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/** Only cached status is used here. Login, installation and provider discovery belong to the child. */
@Composable
internal fun AgentDirectory(
    section: SettingsSection,
    statuses: List<AgentStatusEntry>,
    localState: LocalState?,
    open: (SettingsRoute) -> Unit
) {
    val accents = homeAccents()
    val groups = linkedMapOf<String, MutableList<SettingsRowItem>>()
    fun link(group: String, icon: ImageVector, route: SettingsRoute, title: String) {
        val rows = groups.getOrPut(group) { mutableListOf() }
        val id = when (route) {
            is SettingsRoute.Claude -> route.page.name
            is SettingsRoute.Codex -> route.page.name
            is SettingsRoute.Dsh -> route.page.name
            is SettingsRoute.OpenCode -> route.page.name
            else -> route.section.name
        }
        rows += SettingsRowItem(icon, accents[rows.size % accents.size], title, id) { open(route) }
    }
    fun child(group: String, icon: ImageVector, page: SettingsSection) =
        link(group, icon, SettingsRoute.of(page), page.title)
    val setup = L.settings.agents.setup
    val answers = L.settings.agents.answers
    val tools = L.settings.agents.tools
    val advanced = L.claude.settings.advanced
    val agent = when (section) {
        CLAUDE -> {
            fun page(group: String, icon: ImageVector, p: Claude) = link(group, icon, SettingsRoute.Claude(p), p.title)
            page(setup, Icons.Outlined.AccountCircle, Claude.ACCOUNT)
            page(setup, Icons.Outlined.Cloud, Claude.PROVIDERS)
            page(answers, Icons.Outlined.Tune, Claude.DEFAULTS)
            page(answers, Icons.Outlined.Security, Claude.PERMISSIONS)
            page(answers, Icons.Outlined.Description, Claude.MEMORY)
            page(tools, Icons.Outlined.Hub, Claude.MCP)
            page(tools, Icons.Outlined.Extension, Claude.PLUGINS)
            page(tools, Icons.Outlined.Psychology, Claude.SKILLS)
            page(advanced, Icons.Outlined.Code, Claude.ADVANCED)
            AgentKind.CLAUDE
        }
        CODEX -> {
            fun page(group: String, icon: ImageVector, p: Codex) = link(group, icon, SettingsRoute.Codex(p), p.title)
            page(setup, Icons.Outlined.AccountCircle, Codex.ACCOUNT)
            page(setup, Icons.Outlined.Cloud, Codex.PROVIDERS)
            page(setup, Icons.Outlined.DataUsage, Codex.USAGE)
            page(answers, Icons.Outlined.Security, Codex.PERMISSIONS)
            page(tools, Icons.Outlined.Hub, Codex.MCP)
            page(tools, Icons.Outlined.Extension, Codex.PLUGINS)
            page(tools, Icons.Outlined.Psychology, Codex.SKILLS)
            AgentKind.CODEX
        }
        OPENCODE -> {
            fun page(group: String, icon: ImageVector, p: OpenCode) = link(group, icon, SettingsRoute.OpenCode(p), p.title)
            page(setup, Icons.Outlined.Dns, OpenCode.SERVER)
            page(setup, Icons.Outlined.Cloud, OpenCode.PROVIDERS)
            page(answers, Icons.Outlined.Tune, OpenCode.DEFAULTS)
            page(tools, Icons.Outlined.Hub, OpenCode.MCP)
            page(tools, Icons.Outlined.Psychology, OpenCode.SKILLS)
            AgentKind.OPENCODE
        }
        DSH -> {
            fun page(group: String, icon: ImageVector, p: Dsh) = link(group, icon, SettingsRoute.Dsh(p), p.title)
            page(setup, Icons.Outlined.Dns, Dsh.SERVER)
            page(setup, Icons.Outlined.Cloud, Dsh.PROVIDERS)
            page(answers, Icons.Outlined.Security, Dsh.PERMISSIONS)
            page(tools, Icons.Outlined.Hub, Dsh.MCP)
            page(tools, Icons.Outlined.Extension, Dsh.PLUGINS)
            page(tools, Icons.Outlined.Psychology, Dsh.SKILLS)
            page(advanced, Icons.Outlined.Language, Dsh.BROWSER)
            AgentKind.DSH
        }
        LOCAL -> {
            child(setup, Icons.Outlined.Memory, LOCAL_RUNTIME)
            child(setup, Icons.Outlined.Download, LOCAL_MODELS)
            child(answers, Icons.Outlined.Tune, LOCAL_DEFAULTS)
            AgentKind.LOCAL
        }
        ANTIGRAVITY -> {
            child(setup, Icons.Outlined.Terminal, AGY_CLI)
            child(setup, Icons.Outlined.AccountCircle, AGY_ACCOUNT)
            child(setup, Icons.Outlined.People, AGY_ACCOUNTS)
            child(setup, Icons.Outlined.Cloud, AGY_CLOUD)
            child(answers, Icons.Outlined.Security, COMMANDS)
            child(tools, Icons.Outlined.Hub, MCP)
            child(tools, Icons.Outlined.Psychology, SKILLS_PLUGINS)
            child(tools, Icons.Outlined.Extension, AGY_PLUGINS)
            child(tools, Icons.Outlined.HeadsetMic, AGY_VOICE)
            child(advanced, Icons.Outlined.Lock, AGY_PRIVACY)
            AgentKind.AGY
        }
        else -> return
    }
    val fill = settingsCardColor()
    val place = if (agent == AgentKind.LOCAL) L.common.thisPhone else agentLocation()
    val status = statuses.firstOrNull { it.agent == agent }
    val prerequisite = when {
        localState == LocalState.NO_MODEL -> groups[setup]?.find { it.id == LOCAL_MODELS.name }
        localState == LocalState.NO_RUNTIME -> groups[setup]?.find { it.id == LOCAL_RUNTIME.name }
        agent == AgentKind.AGY && status?.isSignedOut == true -> groups[setup]?.find { it.id == AGY_ACCOUNT.name }
        status != null && !status.isReady && !status.pending -> groups[setup]?.firstOrNull()
        else -> null
    }
    if (prerequisite != null) groups[setup]?.remove(prerequisite)
    SettingsList {
        item("identity") {
            AgentCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    AgentLogo(agent, Modifier.size(24.dp))
                    Column(Modifier.weight(1f)) {
                        Text(L.settings.shell.agentPage(section.title, place), style = MaterialTheme.typography.titleMedium)
                        Text(status?.label ?: localState?.label ?: L.common.loading,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val detail = if (status?.isSignedOut == true && agent in listOf(AgentKind.CODEX, AgentKind.CLAUDE))
                            L.settings.agents.signInOrApi else status?.detail
                        detail?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        if (prerequisite != null) {
            item("needed") { SettingsGroupLabel(L.settings.agents.required) }
            navigationGroup("needed", listOf(prerequisite), fill)
        }
        groups.entries.forEachIndexed { index, (label, rows) ->
            if (rows.isEmpty()) return@forEachIndexed
            item("heading:$index") { SettingsGroupLabel(label) }
            navigationGroup("agent:$index", rows, fill)
        }
    }
}

internal fun agentLocation(): String = when (GlobalContext.runPlace) {
    GlobalContext.RunPlace.ANTIGEM -> L.common.thisPhone
    GlobalContext.RunPlace.CHROOT -> L.common.ubuntuChroot
    GlobalContext.RunPlace.SERVER -> L.common.server
    GlobalContext.RunPlace.PC -> ai.antigem.data.preferences.AuthPreferences.pcOverride?.pcName?.takeIf { it.isNotBlank() } ?: L.settings.agents.computer
}

@Composable
internal fun AgentCard(content: @Composable ColumnScope.() -> Unit) {
    SettingsCardRow {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
internal fun AgentColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().settingsScroll(androidx.compose.foundation.rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(SettingsGap), content = content)
}

@Composable
internal fun AgentTarget(agent: String) {
    Text(L.settings.agents.location(agent, agentLocation()), style = MaterialTheme.typography.titleMedium)
}

@Composable
internal fun AgentJob(kind: String, running: Boolean, exit: Int?, log: String) {
    val action = when (kind) {
        "update" -> L.common.update
        "uninstall", "remove" -> L.common.uninstall
        else -> L.common.install
    }
    val result = when {
        running -> L.common.running
        exit == 0 -> L.common.done
        else -> L.claude.settings.finishedExitExitCode(exit)
    }
    Text(L.settings.agents.job(action, result), Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = if (running || exit == 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error)
    if (running) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (log.isNotBlank()) InstallationLog(log.lines(), kind.hashCode().toLong(), running)
}
