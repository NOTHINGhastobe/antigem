package ai.antigem.ui.settings.runtime

import ai.antigem.ui.settings.*
import ai.antigem.ui.settings.SettingsSection.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Api
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*

@Composable
internal fun TermuxSupportMenu(open: (SettingsSection) -> Unit) {
    val colors = MaterialTheme.colorScheme
    SettingsRowList(listOf(listOf(
        SettingsRowItem(Icons.Outlined.Api, colors.primary, TERMUX_API.title, id = TERMUX_API.name) { open(TERMUX_API) },
        SettingsRowItem(Icons.Outlined.DesktopWindows, colors.primary, X11_DESKTOP.title, id = X11_DESKTOP.name) { open(X11_DESKTOP) }
    )))
}
