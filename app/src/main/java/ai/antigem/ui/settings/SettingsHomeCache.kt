// Adapted from Mangi-11/Eta 0fbbd4b, SettingsScreen.kt, 2026-12-16, GPL-3.0.
package ai.antigem.ui.settings

import ai.antigem.data.files.AntiGemDocumentsProvider
import ai.antigem.data.local.chroot.ChrootManager
import ai.antigem.data.preferences.AuthPreferences
import ai.antigem.i18n.L
import ai.antigem.i18n.LanguageManager
import ai.antigem.ui.components.pet.PetSettings
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// A prepared page has no input or Back ownership. While sliding it owns Back,
// but its status checks still wait for the final frame.
internal val LocalSettingsPresented = compositionLocalOf { true }
internal val LocalSettingsReady = compositionLocalOf { true }
internal val LocalSettingsHomeCache = compositionLocalOf<SettingsHomeCache?> { null }

/** Window-local display hints only. Never retain the Activity, rows or callbacks. */
internal class SettingsHomeCache {
    var filePickerEnabled by mutableStateOf<Boolean?>(null)
    var chroot by mutableStateOf<Boolean?>(null)
    var petLabel by mutableStateOf<String?>(null)
}

@Composable
internal fun rememberSettingsHomeHints(): SettingsHomeCache {
    val hints = LocalSettingsHomeCache.current ?: remember { SettingsHomeCache() }
    val app = LocalContext.current.applicationContext
    if (LocalSettingsReady.current) {
        LaunchedEffect(app, hints) {
            val status = withContext(Dispatchers.IO) {
                AntiGemDocumentsProvider.isEnabled(app) to ChrootManager.isActiveNow()
            }
            hints.filePickerEnabled = status.first
            hints.chroot = status.second
        }
        LaunchedEffect(app, hints, LanguageManager.version) {
            val prefs = withContext(Dispatchers.IO) { AuthPreferences(app) }
            combine(prefs.isGemmyEnabled, prefs.petSettingsJson) { enabled, json ->
                if (enabled) PetSettings.fromJson(json).displayName() else L.common.off
            }.flowOn(Dispatchers.IO).collect { hints.petLabel = it }
        }
    }
    return hints
}

/** Use the latest in-memory value during preparation and subscribe once visible. */
@Composable
internal fun <T> StateFlow<T>.homeValue(): T =
    if (LocalSettingsReady.current) collectAsState().value else value

/** Lazy items leave composition as the user scrolls. Run one-shot checks once
 * per visit and let in-flight work finish until the homepage itself goes away. */
internal class HomeRefreshes(private val page: CoroutineScope) {
    private val started = mutableSetOf<SettingsSection>()

    @Composable
    fun Once(section: SettingsSection, check: suspend () -> Unit) {
        if (LocalSettingsReady.current) LaunchedEffect(this, section) {
            if (started.add(section)) page.launch { check() }
        }
    }
}
