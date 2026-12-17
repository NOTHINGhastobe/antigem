package ai.antigem.ui.settings.home

import ai.antigem.domain.model.AgentKind
import ai.antigem.i18n.L
import ai.antigem.theme.AppColors
import ai.antigem.ui.components.AgentLogo
import ai.antigem.ui.settings.*
import ai.antigem.ui.settings.SettingsSection.*
import ai.antigem.ui.settings.components.SettingsGroupLabel
import ai.antigem.ui.settings.components.SettingsList
import ai.antigem.ui.settings.navigation.SettingsAvailability
import ai.antigem.ui.settings.navigation.SettingsRoute
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

/** Direct links only. Features retain their editors, stores, guards and action handlers. */
@Composable
internal fun SettingsDirectory(
    section: SettingsSection,
    access: SettingsAvailability,
    open: (SettingsRoute) -> Unit
) {
    val color = MaterialTheme.colorScheme.surfaceContainer
    fun link(id: SettingsSection, icon: ImageVector) = SettingsRowItem(
        icon, AppColors.primary, id.title, id = id.name
    ) { open(SettingsRoute.of(id)) }
    val agents = listOf(
        ANTIGRAVITY to AgentKind.AGY, CLAUDE to AgentKind.CLAUDE, OPENCODE to AgentKind.OPENCODE,
        CODEX to AgentKind.CODEX, DSH to AgentKind.DSH, LOCAL to AgentKind.LOCAL
    ).filter { access.allows(it.first) }
    fun agentLinks(tools: Boolean) = agents.mapNotNull { (id, kind) ->
        val target = if (!tools) SettingsRoute.of(id) else when (id) {
            ANTIGRAVITY -> SettingsRoute.of(MCP)
            CLAUDE, OPENCODE, CODEX, DSH -> SettingsRoute.fromSearch(when (id) {
                CLAUDE -> CLAUDE_PAGE
                OPENCODE -> OPENCODE_PAGE
                CODEX -> CODEX_PAGE
                else -> DSH_PAGE
            }, "MCP")
            else -> null
        } ?: return@mapNotNull null
        SettingsRowItem({ AgentLogo(kind, it) }, AppColors.primary, id.title,
            if (tools) MCP.title else null, id = id.name) { open(target) }
    }
    val groups: List<Pair<String?, List<SettingsRowItem>>> = when (section) {
        FLOATING_PILLS -> listOf(
            null to listOf(
                link(PILL_HANDLE, Icons.Outlined.Tune),
                link(PILL_PAGES, Icons.Outlined.Reorder),
                link(PILL_OVERVIEW, Icons.Outlined.Dashboard),
                link(PILL_POSITION, Icons.Outlined.Lock)
            )
        )
        HOME_SCREEN -> listOf(
            null to listOf(
                link(HOME_WIDGETS, Icons.Outlined.Widgets),
                link(HOME_LOOK, Icons.Outlined.Palette),
                link(HOME_CHATS, Icons.Outlined.ChatBubbleOutline),
                link(HOME_MENU, Icons.Outlined.MoreVert),
                link(HOME_SCRIPTS, Icons.Outlined.Code),
                link(HOME_TERMINAL, Icons.Outlined.Terminal),
                link(HOME_SECURITY, Icons.Outlined.Key)
            ),
            L.settings.personal.manage to buildList {
                add(link(JARVIS, Icons.Outlined.Mic))
                if (access.allows(AGY_VOICE)) add(link(AGY_VOICE, Icons.Outlined.RecordVoiceOver))
                add(link(NETWORK_INTERCEPTOR, Icons.Outlined.NetworkCheck))
            }
        )
        CHAT_NAVIGATION -> listOf(
            L.settings.personal.messages to listOf(
                link(MESSAGE_DETAILS, Icons.Outlined.Info), link(AGENT_STEPS, Icons.Outlined.Layers),
                link(CHAT_LINKS, Icons.Outlined.Link), link(STEM_RENDERING, Icons.Outlined.Science)
            ),
            L.settings.personal.sending to listOf(link(MESSAGE_QUEUE, Icons.Outlined.Schedule)),
            L.settings.personal.layout to listOf(
                link(CHAT_HEADER, Icons.Outlined.Tune), link(CHAT_SIDEBAR, Icons.Outlined.History),
                link(CHAT_JUMP, Icons.Outlined.ArrowDownward), link(FLOATING_PILLS, Icons.Outlined.Widgets)
            ),
            L.settings.personal.shortcuts to listOf(
                link(TEXT_SIZE, Icons.Outlined.TextFields), link(NOTIFICATIONS, Icons.Outlined.Notifications),
                link(SLASH_COMMANDS, Icons.Outlined.Bolt)
            )
        )
        AGENTS -> listOf(
            null to listOf(link(AGENT_SELECTION, Icons.Outlined.Tune)),
            null to agentLinks(false),
            L.settings.home.shared to listOf(
                link(GLOBAL_CONTEXT, Icons.Outlined.Subject), link(AGENT_MEMORY, Icons.Outlined.History),
                link(EGM, Icons.Outlined.Groups), link(MESSAGE_QUEUE, Icons.Outlined.Schedule),
                link(NOTIFICATIONS, Icons.Outlined.Notifications)
            )
        )
        CONNECTIONS -> listOf(null to listOf(
            link(SERVERS, Icons.Outlined.Dns), link(CONNECT_PC, Icons.Outlined.Computer),
            link(GITHUB, Icons.Outlined.AccountTree)
        ))
        DEVICE_TOOLS -> listOf(
            null to listOf(link(ADB_CONNECT, Icons.Outlined.PhonelinkSetup),
                link(ANDROID_AUTOMATION, Icons.Outlined.TouchApp)),
            null to buildList {
                add(link(REA, Icons.Outlined.BugReport))
                if (access.allows(ANDROID_DEV)) add(link(ANDROID_DEV, Icons.Outlined.Android))
                add(link(NETWORK_INTERCEPTOR, Icons.Outlined.NetworkCheck))
            }
        )
        EXTENSIONS -> listOf(
            null to listOf(link(SLASH_COMMANDS, Icons.Outlined.Bolt), link(WEBVIEW_EXTENSIONS, Icons.Outlined.Extension)),
            L.settings.home.tools to agentLinks(true)
        )
        DATA_RECOVERY -> listOf(
            null to buildList {
                add(link(FILE_PICKER, Icons.Outlined.FolderShared))
                if (access.allows(BACKUPS)) add(link(BACKUPS, Icons.Outlined.Backup))
                add(link(PROJECT_CHECKPOINTS, Icons.Outlined.History))
            },
            null to listOf(link(DATA_PROTECTION, Icons.Outlined.Security))
        )
        ABOUT_HELP -> listOf(
            null to listOf(link(ABOUT, Icons.Outlined.Info), link(UPDATES, Icons.Outlined.SystemUpdateAlt),
                link(CHANGELOG, Icons.Outlined.History)),
            null to buildList {
                add(link(TROUBLESHOOT, Icons.Outlined.HealthAndSafety))
                if (access.allows(DONATE)) add(link(DONATE, Icons.Outlined.FavoriteBorder))
            }
        )
        else -> emptyList()
    }
    SettingsList {
        groups.forEachIndexed { index, (heading, rows) ->
            if (heading != null && rows.isNotEmpty()) item("label:$index", "heading") { SettingsGroupLabel(heading) }
            navigationGroup(section.name + index, rows, color)
        }
    }
}

@Composable
internal fun DirectoryLinks(vararg destinations: Pair<SettingsSection, ImageVector>, open: (SettingsSection) -> Unit) {
    SettingsRowGroup(destinations.map { (id, icon) ->
        SettingsRowItem(icon, AppColors.primary, id.title, id = id.name) { open(id) }
    }, MaterialTheme.colorScheme.surfaceContainer)
}
