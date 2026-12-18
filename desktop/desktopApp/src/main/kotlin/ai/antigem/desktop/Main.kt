package ai.antigem.desktop

import ai.antigem.i18n.L
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel

fun main(args: Array<String>) = application {
    val appScope = rememberCoroutineScope { Dispatchers.Main.immediate }
    val language = DesktopLanguage.state
    LaunchedEffect(Unit) {
        val option = args.firstOrNull { it.startsWith("--language=") } ?: return@LaunchedEffect
        if (!DesktopLanguage.apply(option.substringAfter('='))) {
            System.err.println("Could not load the requested AntiGem language. Keeping the current language.")
        }
    }

    Window(
        title = L.settings.shell.antigem,
        resizable = true,
        onCloseRequest = {
            appScope.cancel()
            exitApplication()
        },
    ) {
        CompositionLocalProvider(
            LocalLanguageVersion provides language.version,
            LocalLayoutDirection provides if (language.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {}
    }
}
