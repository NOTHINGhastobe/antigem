// Adapted from Mangi-11/Eta 0fbbd4b, screens/settings/SettingsScreen.kt, GPL-3.0.
package ai.antigem.ui.settings.home

import ai.antigem.i18n.L
import ai.antigem.theme.isAppInDarkTheme
import ai.antigem.ui.settings.SettingsRowItem
import ai.antigem.ui.settings.SettingsSection
import ai.antigem.ui.settings.SettingsSection.*
import ai.antigem.ui.settings.components.SettingsGroupLabel
import ai.antigem.ui.settings.components.SettingsList
import ai.antigem.ui.settings.navigation.SettingsAvailability
import ai.antigem.ui.settings.navigationGroup
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** No runtime, account or package reads in the drawer's preparation slot. */
@Composable
internal fun SettingsHome(access: SettingsAvailability, open: (SettingsSection) -> Unit) {
    val dark = isAppInDarkTheme()
    val colors = MaterialTheme.colorScheme
    // Preserve tinted surfaces for custom themes and use charcoal on the black canvas.
    val card = if (dark && colors.surface == Color.Black) Color(0xFF1B1B1B) else colors.surfaceContainer
    val blue = if (dark) Color(0xFF3287FF) else Color(0xFF1264D5)
    val green = if (dark) Color(0xFF28BC4B) else Color(0xFF098340)
    val amber = if (dark) Color(0xFFECA900) else Color(0xFF996200)
    val orange = if (dark) Color(0xFFFF850D) else Color(0xFFC45300)
    val violet = if (dark) Color(0xFFA388FF) else Color(0xFF7651C7)
    val icons = SettingsHomeIcons
    fun row(section: SettingsSection, icon: ImageVector, tint: Color, title: String = section.title) =
        SettingsRowItem(icon, tint, title, id = section.name) { open(section) }
    val personal = listOf(
        row(APPEARANCE, icons.Appearance, green),
        row(CHAT_NAVIGATION, icons.Chat, blue),
        row(NOTIFICATIONS, icons.Alerts, amber, L.settings.home.notifications),
        row(LANGUAGE, icons.Language, violet, L.settings.home.language),
        row(HOME_SCREEN, icons.Home, orange)
    )
    val ai = listOf(
        row(AGENTS, icons.Agents, blue),
        row(JARVIS, icons.Voice, violet),
        row(TEAMS, icons.Teams, green)
    )
    val workspace = listOf(
        row(TERMINAL, icons.Terminal, green),
        row(CONNECTIONS, icons.Connections, blue),
        row(DEVICE_TOOLS, icons.Device, green),
        row(EXTENSIONS, icons.Extensions, orange)
    )
    val app = buildList {
        add(row(DATA_RECOVERY, icons.Recovery, green))
        add(row(ABOUT_HELP, icons.Info, blue))
        if (access.allows(DEVELOPER)) add(row(DEVELOPER, icons.Developer, violet))
    }
    // The shared list already supplies 12 dp on each side.
    SettingsList(Modifier.padding(horizontal = 4.dp)) {
        item("nav:personal:THEMES", "theme") { ThemeCard(orange) { open(THEMES) } }
        item("personal", "heading") { SettingsGroupLabel(L.settings.home.personalize) }
        navigationGroup("personal", personal, card, home = true)
        item("ai", "heading") { SettingsGroupLabel(L.browser.screen.ai) }
        navigationGroup("ai", ai, card, home = true)
        item("workspace", "heading") { SettingsGroupLabel(L.common.workspace) }
        navigationGroup("workspace", workspace, card, home = true)
        item("app", "heading") { SettingsGroupLabel(L.components.interactiveUiView.app) }
        navigationGroup("app", app, card, home = true)
    }
}

/** Search results keep the extra context omitted from the main list. */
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
