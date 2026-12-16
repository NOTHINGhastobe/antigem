package ai.antigem.ui.settings.appearance

import ai.antigem.i18n.L
import ai.antigem.theme.AppColors
import ai.antigem.theme.CustomFonts
import ai.antigem.theme.FontOption
import ai.antigem.theme.FontTarget
import ai.antigem.theme.ThemeTerminal
import ai.antigem.ui.components.rememberFilePickerLauncher
import ai.antigem.ui.settings.LocalSettingsPresented
import ai.antigem.ui.settings.LocalSettingsReady
import ai.antigem.ui.settings.SettingsSection
import ai.antigem.ui.settings.components.*
import ai.antigem.ui.settings.search.SearchableSetting
import android.net.Uri
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private const val IMPORT = "import"
private const val REMOVE = "remove"

/** One picker per visit. Keep its destination across activity recreation and lazy row disposal. */
@Composable
internal fun CustomFontsPage(chatScale: Float) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var choosing by rememberSaveable { mutableStateOf<FontTarget?>(null) }
    var removing by rememberSaveable { mutableStateOf<FontTarget?>(null) }
    var replacement by rememberSaveable { mutableStateOf<Uri?>(null) }
    var updating by remember { mutableStateOf<FontTarget?>(null) }
    if (LocalSettingsReady.current) DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) ThemeTerminal.refreshIfChangedAsync(context)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    fun change(target: FontTarget, action: suspend () -> Boolean) {
        if (updating != null) return
        updating = target
        scope.launch {
            try {
                if (!action()) Toast.makeText(context, L.settings.fonts.failed, Toast.LENGTH_LONG).show()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                Toast.makeText(context, L.settings.fonts.failed, Toast.LENGTH_LONG).show()
            } finally {
                updating = null
            }
        }
    }
    val picker = rememberFilePickerLauncher(ActivityResultContracts.OpenDocument()) { uri ->
        val target = choosing
        choosing = null
        if (target != null && uri != null) {
            if (target == FontTarget.TERMINAL && ThemeTerminal.hasCustomFont) replacement = uri
            else change(target) { CustomFonts.importFile(target, uri) }
        }
    }
    val choose: (FontTarget, String) -> Unit = { target, key ->
        if (updating == null && choosing == null) when (key) {
            IMPORT -> {
                choosing = target
                picker.launch(arrayOf("*/*"))
            }
            REMOVE -> removing = target
            else -> change(target) {
                val option = FontOption.valueOf(key)
                // Releasing a terminal override follows Termux again, including external changes.
                val follow = target == FontTarget.TERMINAL && option == FontOption.FILE
                CustomFonts.select(target, if (follow) FontOption.DEFAULT else option)
            }
        }
    }
    SettingsForm {
        part("app", "font", "settings.fonts.app") {
            SearchableSetting(SettingsSection.CUSTOM_FONTS, L.settings.fonts.app,
                hint = L.settings.fonts.appHint, keywords = "typeface custom ttf otf interface") {
                FontCard(FontTarget.APP, L.settings.fonts.app, L.settings.fonts.appHint,
                    updating, choose)
            }
        }
        part("chat", "font", "settings.fonts.chat") {
            SearchableSetting(SettingsSection.CUSTOM_FONTS, L.settings.fonts.chat,
                hint = L.settings.fonts.chatHint, keywords = "typeface custom ttf otf messages composer markdown") {
                FontCard(FontTarget.CHAT, L.settings.fonts.chat, L.settings.fonts.chatHint,
                    updating, choose, chatScale)
            }
        }
        part("terminal", "font", "settings.dialog.terminalFont") {
            SearchableSetting(SettingsSection.CUSTOM_FONTS, L.settings.dialog.terminalFont,
                hint = L.settings.fonts.terminalHint, keywords = "typeface ttf otf nerd font powerlevel10k termux") {
                FontCard(FontTarget.TERMINAL, L.settings.dialog.terminalFont, L.settings.fonts.terminalHint,
                    updating, choose)
            }
        }
        part("editor", "font", "settings.fonts.editor") {
            SearchableSetting(SettingsSection.CUSTOM_FONTS, L.settings.fonts.editor,
                hint = L.settings.fonts.editorHint, keywords = "typeface custom ttf otf ide monospace code editor") {
                FontCard(FontTarget.EDITOR, L.settings.fonts.editor, L.settings.fonts.editorHint,
                    updating, choose)
            }
        }
    }
    if (!LocalSettingsPresented.current) return
    removing?.let { target ->
        SettingsRemoval(L.settings.fonts.remove, if (target == FontTarget.TERMINAL)
            L.settings.fonts.removeTerminal else L.settings.fonts.removeCopy, cancel = { removing = null }) {
            removing = null
            change(target) { CustomFonts.removeFile(target) }
        }
    }
    replacement?.let { uri ->
        AlertDialog(
            onDismissRequest = { replacement = null },
            title = { Text(L.settings.dialog.terminalFont) },
            text = { Text(L.settings.fonts.replaceTerminal) },
            confirmButton = {
                Button(onClick = {
                    replacement = null
                    change(FontTarget.TERMINAL) { CustomFonts.importFile(FontTarget.TERMINAL, uri) }
                }) { Text(L.settings.fonts.replace) }
            },
            dismissButton = { TextButton({ replacement = null }) { Text(L.common.cancel) } }
        )
    }
}

@Composable
private fun FontCard(
    target: FontTarget, title: String, hint: String, updating: FontTarget?,
    choose: (FontTarget, String) -> Unit, chatScale: Float = 1f
) {
    val current = CustomFonts.current(target)
    val file = CustomFonts.savedFile(target)
    val options = buildList {
        if (!target.fixedWidth) {
            add(FontOption.DEFAULT.name to L.common.default)
            add(FontOption.SERIF.name to L.settings.fonts.serif)
        }
        add(FontOption.MONO.name to if (target.fixedWidth) L.settings.fonts.defaultMono else L.settings.fonts.mono)
        add(FontOption.JETBRAINS.name to L.settings.fonts.jetbrains)
        if (file != null) add(FontOption.FILE.name to file.ifBlank { L.settings.fonts.imported })
        add(IMPORT to L.settings.fonts.importFile)
        if (file != null) add(REMOVE to L.settings.fonts.remove)
    }
    val colors = MaterialTheme.colorScheme
    val canvas = when (target) {
        FontTarget.APP -> colors.surface
        FontTarget.CHAT -> ai.antigem.theme.LocalChatScheme.current.material.surface
        FontTarget.TERMINAL -> ThemeTerminal.bg
        FontTarget.EDITOR -> AppColors.editorBg
    }
    val uneven = remember(target, current.face) {
        target.fixedWidth && current.option == FontOption.FILE && android.graphics.Paint().run {
            typeface = current.face
            textSize = 64f
            kotlin.math.abs(measureText("i") - measureText("W")) > 1f
        }
    }
    SettingsCardRow {
        SettingsChoice(title, current.option.name, options) { choose(target, it) }
        if (updating == target) LinearProgressIndicator(Modifier.fillMaxWidth())
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = RoundedCornerShape(12.dp), color = canvas) {
                Box(Modifier.fillMaxWidth().padding(12.dp)) {
                    when (target) {
                        FontTarget.CHAT -> MessageSample(chatScale)
                        FontTarget.APP -> Text(L.settings.dialog.thisIsHowTheAppsText, fontFamily = current.family,
                            color = colors.onSurface, style = MaterialTheme.typography.bodyLarge)
                        FontTarget.EDITOR, FontTarget.TERMINAL -> {
                            val terminal = target == FontTarget.TERMINAL
                            Text(if (terminal) L.settings.shell.fontSample else L.settings.fonts.codeSample,
                                fontFamily = current.family, color = if (terminal) ThemeTerminal.on(Color.White) else AppColors.editorText,
                                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr))
                        }
                    }
                }
            }
            if (uneven) Text(L.settings.fonts.proportional, style = MaterialTheme.typography.bodySmall,
                color = colors.error, fontFamily = FontFamily.Default)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                fontFamily = FontFamily.Default)
        }
    }
}
