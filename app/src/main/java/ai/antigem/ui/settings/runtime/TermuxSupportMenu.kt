package ai.antigem.ui.settings.runtime

import ai.antigem.data.local.LocalEnvironmentManager
import ai.antigem.data.x11.X11DesktopManager
import ai.antigem.i18n.L
import ai.antigem.ui.settings.*
import ai.antigem.ui.settings.SettingsSection.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Api
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Keep the two links usable while display hints load. */
@Composable
internal fun TermuxSupportMenu(open: (SettingsSection) -> Unit) {
    val context = LocalContext.current.applicationContext
    val colors = MaterialTheme.colorScheme
    var external by remember { mutableStateOf<Boolean?>(null) }
    if (LocalSettingsReady.current) LaunchedEffect(context) {
        external = withContext(Dispatchers.IO) {
            LocalEnvironmentManager.getTermuxApiProvider(context) == LocalEnvironmentManager.TERMUX_API_PROVIDER_EXTERNAL
        }
        X11DesktopManager.init(context)
        X11DesktopManager.refresh()
    }
    val x11 = X11DesktopManager.state.homeValue()
    SettingsRowList(listOf(listOf(
        SettingsRowItem(Icons.Outlined.Api, colors.primary, TERMUX_API.title, when (external) {
            true -> L.settings.dialog.termuxApiApp
            false -> L.common.builtIn
            null -> L.common.loading
        }, id = TERMUX_API.name) { open(TERMUX_API) },
        SettingsRowItem(Icons.Outlined.DesktopWindows, colors.primary, X11_DESKTOP.title,
            if (x11.running) L.common.running else X11_DESKTOP.subtitle, id = X11_DESKTOP.name) { open(X11_DESKTOP) }
    )), colors.surfaceContainer)
}
