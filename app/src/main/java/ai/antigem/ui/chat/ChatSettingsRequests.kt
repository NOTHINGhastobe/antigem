package ai.antigem.ui.chat

import ai.antigem.data.jarvis.JarvisController
import ai.antigem.theme.AppFontScale
import ai.antigem.ui.opencode.OpenCodeSettingsPage
import ai.antigem.ui.opencode.OpenCodeUiEvents
import ai.antigem.ui.settings.SettingsSection
import ai.antigem.ui.settings.navigation.SettingsLaunch
import ai.antigem.ui.settings.navigation.SettingsRoute
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import kotlinx.coroutines.flow.collect

/** Temporary bridge for app-wide requests until each window owns its visits. */
@Composable
internal fun ChatSettingsRequests(
    vm: ChatViewModel,
    visible: Boolean,
    onLaunch: (SettingsLaunch) -> Unit
) {
    val launch by rememberUpdatedState(onLaunch)
    val window = LocalWindowInfo.current
    val context = LocalContext.current
    LaunchedEffect(context) {
        if (AppFontScale.consumeReopenSettings(context)) launch(SettingsLaunch(SettingsSection.APPEARANCE))
    }

    val jarvis by JarvisController.settingsRequest.collectAsState()
    val pending by vm.requestedSettingsSection.collectAsState()
    val canReceive = visible && window.isWindowFocused
    LaunchedEffect(canReceive, jarvis, pending) {
        if (canReceive) {
            val name = jarvis
            if (name != null && JarvisController.consumeSettingsRequest(name)) launch(SettingsLaunch.named(name))
            val request = pending
            if (request != null && vm.consumeRequestedSettingsSection(request)) launch(request)
        }
    }
    // Reconnect in Settings on an OpenCode error card.
    LaunchedEffect(visible, window) {
        if (visible) OpenCodeUiEvents.openProviders.collect {
            if (window.isWindowFocused) launch(SettingsLaunch(SettingsRoute.OpenCode(OpenCodeSettingsPage.PROVIDERS)))
        }
    }
}
