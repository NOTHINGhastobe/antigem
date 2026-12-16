package ai.antigem.ui.settings.terminal

import ai.antigem.i18n.L
import ai.antigem.theme.ThemeTerminal
import ai.antigem.ui.components.rememberFilePickerLauncher
import ai.antigem.ui.settings.*
import ai.antigem.ui.settings.components.*
import ai.antigem.ui.settings.search.SearchableSetting
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch

/** Register once per visit. Scrolling the preview offscreen cannot lose a picker result. */
@Composable
internal fun rememberTerminalFontRow(): @Composable () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var updating by remember { mutableStateOf(false) }
    if (LocalSettingsReady.current) DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) ThemeTerminal.refreshIfChangedAsync(context)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val picker = rememberFilePickerLauncher(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            updating = true
            try {
                val ok = ThemeTerminal.importFont(context, uri)
                Toast.makeText(context, if (ok) L.settings.dialog.terminalFontUpdated else L.settings.dialog.terminalFontInvalid,
                    Toast.LENGTH_SHORT).show()
            } finally { updating = false }
        }
    }
    return {
        val custom = ThemeTerminal.hasCustomFont
        SettingsCardRow {
            SearchableSetting(SettingsSection.TERMINAL, L.settings.dialog.terminalFont,
                hint = L.settings.dialog.terminalFontHint, keywords = "typeface ttf otf nerd font powerlevel10k termux") {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(L.settings.dialog.terminalFont, style = MaterialTheme.typography.titleSmall)
                    Text(if (custom) ThemeTerminal.customFontLabel ?: "~/.termux/font.ttf" else L.settings.dialog.terminalFontHint,
                        style = MaterialTheme.typography.bodySmall)
                    Row {
                        if (custom) TextButton(enabled = !updating, onClick = {
                            scope.launch {
                                updating = true
                                try {
                                    ThemeTerminal.resetFont(context)
                                    Toast.makeText(context, L.settings.dialog.terminalFontResetDone, Toast.LENGTH_SHORT).show()
                                } finally { updating = false }
                            }
                        }) { Text(L.settings.dialog.terminalFontReset) }
                        Button(enabled = !updating, onClick = { picker.launch(arrayOf("*/*")) }) {
                            Text(if (custom) L.settings.dialog.terminalFontChange else L.settings.dialog.terminalFontChoose)
                        }
                    }
                    if (custom) Surface(Modifier.fillMaxWidth(), color = ThemeTerminal.bg) {
                        val face = ThemeTerminal.typeface
                        Text(L.settings.shell.fontSample, Modifier.padding(12.dp), fontFamily = remember(face) { FontFamily(face) },
                            color = ThemeTerminal.on(Color.White))
                    }
                }
            }
        }
    }
}
