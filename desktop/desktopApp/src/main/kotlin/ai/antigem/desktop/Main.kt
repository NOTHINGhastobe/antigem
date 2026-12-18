package ai.antigem.desktop

import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel

fun main() = application {
    val appScope = rememberCoroutineScope { Dispatchers.Main.immediate }

    Window(
        title = "AntiGem",
        resizable = true,
        onCloseRequest = {
            appScope.cancel()
            exitApplication()
        },
    ) {}
}
