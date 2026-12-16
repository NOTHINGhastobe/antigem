// Based on Mangi-11/Eta 0fbbd4b, screens/settings/SettingsScreen.kt, GPL-3.0.
package ai.antigem.ui.settings.home

import ai.antigem.domain.model.AgentKind
import ai.antigem.ui.components.AgentLogo
import ai.antigem.ui.settings.SettingsRowItem
import ai.antigem.ui.settings.SettingsRowList
import ai.antigem.ui.settings.SettingsSection
import ai.antigem.ui.settings.SettingsSection.*
import ai.antigem.ui.settings.navigation.SettingsAvailability
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

/** Keep the original routes until the home hierarchy moves. No account or device probes here. */
@Composable
internal fun SettingsHome(access: SettingsAvailability, chroot: Boolean?, open: (SettingsSection) -> Unit) {
    val colors = MaterialTheme.colorScheme
    fun row(section: SettingsSection, icon: ImageVector) =
        SettingsRowItem(icon, colors.primary, section.title, section.subtitle, id = section.name) { open(section) }
    fun agent(section: SettingsSection, kind: AgentKind) =
        SettingsRowItem({ AgentLogo(kind, it) }, colors.primary, section.title, section.subtitle,
            id = section.name) { open(section) }
    val groups = listOf(
        listOf(
            row(THEMES, Icons.Outlined.Palette), row(LANGUAGE, Icons.Outlined.Translate),
            row(APPEARANCE, Icons.Outlined.Tune), row(PETS, Icons.Outlined.Pets),
            row(HOME_SCREEN, Icons.Outlined.Widgets), row(FILE_PICKER, Icons.Outlined.FolderShared),
            row(STEM_RENDERING, Icons.Outlined.Science), row(SERVERS, Icons.Outlined.Dns),
            row(CONNECT_PC, Icons.Outlined.Computer)
        ),
        buildList {
            add(row(AGENTS, Icons.Outlined.SmartToy))
            if (access.allows(ANTIGRAVITY)) add(agent(ANTIGRAVITY, AgentKind.AGY))
            if (access.allows(CLAUDE)) add(agent(CLAUDE, AgentKind.CLAUDE))
            if (access.allows(OPENCODE)) add(agent(OPENCODE, AgentKind.OPENCODE))
            if (access.allows(CODEX)) add(agent(CODEX, AgentKind.CODEX))
            if (access.allows(DSH)) add(agent(DSH, AgentKind.DSH))
            if (access.allows(LOCAL)) add(row(LOCAL, Icons.Outlined.Memory))
            add(row(TEAMS, Icons.Outlined.Groups))
            add(row(JARVIS, Icons.Outlined.RecordVoiceOver))
        },
        listOf(row(WEBVIEW_EXTENSIONS, Icons.Outlined.Extension), row(SLASH_COMMANDS, Icons.Outlined.Bolt),
            row(PROJECT_CHECKPOINTS, Icons.Outlined.History)),
        buildList {
            add(row(TERMINAL, Icons.Outlined.Terminal))
            add(row(GITHUB, Icons.Outlined.AccountTree))
            add(row(ADB_CONNECT, Icons.Outlined.PhonelinkSetup))
            add(row(ANDROID_AUTOMATION, Icons.Outlined.TouchApp))
            add(row(NETWORK_INTERCEPTOR, Icons.Outlined.NetworkCheck))
            add(row(REA, Icons.Outlined.BugReport))
            if (access.allows(ANDROID_DEV)) add(row(ANDROID_DEV, Icons.Outlined.Android))
            when (chroot) {
                true -> add(row(X11_DESKTOP, Icons.Outlined.DesktopWindows))
                false -> add(row(TERMUX_SUPPORT, Icons.Outlined.Cable))
                null -> Unit
            }
        },
        buildList {
            if (access.allows(BACKUPS)) add(row(BACKUPS, Icons.Outlined.Backup))
            add(row(DATA_PROTECTION, Icons.Outlined.Security))
        },
        buildList {
            add(row(UPDATES, Icons.Outlined.SystemUpdateAlt))
            add(row(TROUBLESHOOT, Icons.Outlined.HealthAndSafety))
            add(row(ABOUT, Icons.Outlined.Info))
            if (access.allows(DEVELOPER)) add(row(DEVELOPER, Icons.Outlined.DeveloperMode))
        },
        if (access.allows(DONATE)) listOf(row(DONATE, Icons.Outlined.FavoriteBorder)) else emptyList()
    )
    SettingsRowList(groups, colors.surfaceContainer)
}
