// Adapted from Mangi-11/Eta 0fbbd4b, screens/settings/SettingsScreen.kt, GPL-3.0.
package ai.antigem.ui.settings.home

import ai.antigem.i18n.L
import ai.antigem.theme.AppColors
import ai.antigem.ui.settings.SettingsRowItem
import ai.antigem.ui.settings.SettingsSection
import ai.antigem.ui.settings.SettingsSection.*
import ai.antigem.ui.settings.components.SettingsGroupLabel
import ai.antigem.ui.settings.components.SettingsList
import ai.antigem.ui.settings.navigation.SettingsAvailability
import ai.antigem.ui.settings.navigationGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** No runtime, account or package reads in the drawer's preparation slot. */
@Composable
internal fun SettingsHome(access: SettingsAvailability, open: (SettingsSection) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val c = AppColors
    fun row(section: SettingsSection, icon: ImageVector, tint: Color) =
        SettingsRowItem(icon, tint, section.title, section.homeSummary, id = section.name) { open(section) }
    val personal = listOf(
        row(CHAT_NAVIGATION, Icons.Outlined.Forum, c.info),
        row(NOTIFICATIONS, Icons.Outlined.Notifications, c.warning)
    )
    val ai = listOf(
        row(AGENTS, Icons.Outlined.SmartToy, c.accentIndigo),
        row(JARVIS, Icons.Outlined.GraphicEq, c.accentTeal),
        row(TEAMS, Icons.Outlined.Groups, c.info)
    )
    val workspace = listOf(
        row(TERMINAL, Icons.Outlined.Terminal, c.accentTeal),
        row(CONNECTIONS, Icons.Outlined.Devices, c.info),
        row(DEVICE_TOOLS, Icons.Outlined.PhonelinkSetup, c.accentIndigo),
        row(EXTENSIONS, Icons.Outlined.Extension, c.accentAlt)
    )
    val app = buildList {
        add(row(LANGUAGE, Icons.Outlined.Translate, c.info))
        add(row(HOME_SCREEN, Icons.Outlined.Widgets, c.accentPink))
        add(row(DATA_RECOVERY, Icons.Outlined.FolderShared, c.accentTeal))
        add(row(ABOUT_HELP, Icons.Outlined.Info, colors.primary))
        if (access.allows(DEVELOPER)) add(row(DEVELOPER, Icons.Outlined.DeveloperMode, c.accentAlt))
    }
    SettingsList {
        item("nav:personal:APPEARANCE", "appearance") { AppearanceCard { open(APPEARANCE) } }
        item("personal", "heading") { SettingsGroupLabel(L.settings.home.personalize) }
        navigationGroup("personal", personal, colors.surfaceContainer, showIconBackground = false)
        item("ai", "heading") { SettingsGroupLabel(L.browser.screen.ai) }
        navigationGroup("ai", ai, colors.surfaceContainer, showIconBackground = false)
        item("workspace", "heading") { SettingsGroupLabel(L.common.workspace) }
        navigationGroup("workspace", workspace, colors.surfaceContainer, showIconBackground = false)
        item("app", "heading") { SettingsGroupLabel(L.components.interactiveUiView.app) }
        navigationGroup("app", app, colors.surfaceContainer, showIconBackground = false)
    }
}

internal val SettingsSection.homeSummary: String
    get() = when (this) {
        SettingsSection.APPEARANCE -> L.settings.home.appearanceHint
        SettingsSection.AGENTS -> L.settings.home.agentsHint
        SettingsSection.LANGUAGE -> L.settings.home.languageHint
        SettingsSection.JARVIS -> L.settings.home.jarvisHint
        SettingsSection.TEAMS -> L.settings.home.teamsHint
        SettingsSection.TERMINAL -> L.settings.home.terminalHint
        SettingsSection.DEVELOPER -> L.settings.home.developerHint
        SettingsSection.HOME_SCREEN -> L.settings.home.homeHint
        else -> subtitle
    }
