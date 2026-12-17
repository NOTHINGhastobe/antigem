package ai.antigem.ui.settings.appearance

import ai.antigem.i18n.L
import ai.antigem.theme.*
import ai.antigem.ui.settings.SettingsSection
import ai.antigem.ui.settings.components.*
import ai.antigem.ui.settings.search.SearchableSetting
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt

internal fun percent(scale: Float) = L.settings.shell.percent((scale * 100).roundToInt())

@Composable
private fun PercentSlider(
    title: String, scale: Float, range: ClosedFloatingPointRange<Float>,
    change: (Float) -> Unit, finish: (() -> Unit)? = null
) {
    val intervals = ((range.endInclusive - range.start) * 100).roundToInt()
    SettingsSlider(title, scale, range, intervals - 1, ::percent,
        { change((it * 100).roundToInt() / 100f) }, onFinished = finish)
}

/** Replace just the activity multiplier, preserving Android's own font scale and sp conversion. */
@Composable
private fun SampleScale(scale: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val fontScale = AppFontScale.forMessages(density.fontScale, LocalAppFontScale.current, scale)
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale), content = content)
}

@Composable
internal fun MessageSample(scale: Float) = SampleScale(scale) {
    val c = LocalChatScheme.current.material
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(L.settings.eta.question, Modifier.align(Alignment.End)
            .background(c.surfaceContainerHigh, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
            style = ChatType.user, color = c.onSurface)
        Text(L.settings.eta.answer, style = ChatType.answer.body, color = c.onSurface)
        Text(L.settings.eta.code, Modifier.background(c.surfaceContainer, RoundedCornerShape(8.dp)).padding(6.dp),
            style = ChatType.answer.code, color = c.onSurface)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TextSizePage(chatScale: Float, changeChat: (Float) -> Unit, applyApp: (Float) -> Unit) {
    val applied = LocalAppFontScale.current
    var pending by rememberSaveable(applied) { mutableFloatStateOf(applied) }
    // Keep the thumb and preview independent of the DataStore round trip through ChatScreen.
    var dragging by remember { mutableStateOf<Float?>(null) }
    var selected by remember(chatScale) { mutableFloatStateOf(chatScale) }
    fun selectChat(scale: Float) {
        selected = scale
        changeChat(scale)
    }
    SettingsForm {
        part("app", "slider", "settings.dialog.appTextSize", "settings.dialog.reset", "settings.dialog.apply") {
            SettingsCardRow {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SearchableSetting(SettingsSection.TEXT_SIZE, L.settings.dialog.appTextSize,
                        hint = L.settings.dialog.settingsListsMenusAndDialogsChat, keywords = "font zoom scale bigger smaller") {
                        PercentSlider(L.settings.dialog.appTextSize, pending, AppFontScale.MIN..AppFontScale.MAX,
                            { pending = it })
                    }
                    SampleScale(pending) {
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(L.settings.dialog.appearance, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                                }
                                HorizontalDivider()
                                Text(L.settings.dialog.thisIsHowTheAppsText, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    Text(L.settings.dialog.settingsListsMenusAndDialogsChat, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                        SearchableSetting(SettingsSection.TEXT_SIZE, L.settings.dialog.reset, keywords = "app text size default") {
                            TextButton({ pending = 1f }, enabled = pending != 1f) { Text(L.settings.dialog.reset) }
                        }
                        SearchableSetting(SettingsSection.TEXT_SIZE, L.settings.dialog.apply, keywords = "app text size restart") {
                            Button({ applyApp(pending) }, enabled = pending != applied) { Text(L.settings.dialog.apply) }
                        }
                    }
                }
            }
        }
        part("chat", "slider", "settings.dialog.chatTextSize", "settings.eta.presets") {
            SettingsCardRow {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SearchableSetting(SettingsSection.TEXT_SIZE, L.settings.dialog.chatTextSize,
                        hint = L.settings.dialog.scalesMessagesMarkdownAndCodeBlocks,
                        keywords = "font zoom scale messages bigger smaller replies", jarvis = "chat_font_scale") {
                        PercentSlider(L.settings.dialog.chatTextSize, dragging ?: selected, .75f..1.60f,
                            { dragging = it }) {
                            dragging?.let(::selectChat)
                            dragging = null
                        }
                    }
                    Surface(shape = RoundedCornerShape(14.dp), color = LocalChatScheme.current.material.surface) {
                        Box(Modifier.padding(12.dp)) { MessageSample(dragging ?: selected) }
                    }
                    Text(L.settings.dialog.scalesMessagesMarkdownAndCodeBlocks, style = MaterialTheme.typography.bodySmall)
                    SearchableSetting(SettingsSection.TEXT_SIZE, L.settings.eta.presets, keywords = "chat size small medium large huge") {
                        Column {
                            Text(L.settings.eta.presets, style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(.85f to L.settings.dialog.small, 1f to L.settings.dialog.normal,
                                    1.15f to L.settings.dialog.medium, 1.30f to L.settings.dialog.large,
                                    1.50f to L.settings.dialog.huge).forEach { (scale, label) ->
                                    FilterChip(abs((dragging ?: selected) - scale) < .001f, { selectChat(scale) }, label = { Text(label) })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
