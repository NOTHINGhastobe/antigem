package ai.antigem.ui.settings.appearance

import ai.antigem.i18n.L
import ai.antigem.theme.*
import ai.antigem.ui.components.LocalChatLive
import ai.antigem.ui.components.NewChatEmblem
import ai.antigem.ui.components.capturePage
import ai.antigem.ui.components.livePanel
import ai.antigem.ui.components.rememberPane
import ai.antigem.ui.settings.*
import ai.antigem.ui.settings.components.*
import ai.antigem.ui.settings.search.SearchableSetting
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppearancePage(mode: String, chatScale: Float, open: (SettingsSection) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val available = ModernUi.effectsAvailable(LocalView.current)
    var welcome by rememberSaveable { mutableStateOf(false) }
    val sample = remember { BringIntoViewRequester() }
    val inset = LocalSearchInset.current
    var sampleHeight by remember { mutableIntStateOf(0) }
    suspend fun revealSample() {
        withFrameNanos { }
        sample.bringIntoView(androidx.compose.ui.geometry.Rect(0f, -inset(), 1f, sampleHeight.toFloat()))
    }
    val scope = rememberCoroutineScope()
    val pet = rememberPetPreferences()
    Column(Modifier.fillMaxSize().settingsScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
        Spacer(Modifier.height(12.dp))
        Box(Modifier.bringIntoViewRequester(sample).onGloballyPositioned { sampleHeight = it.size.height }) {
            ChatSample(chatScale, welcome)
        }
        SearchableSetting(SettingsSection.APPEARANCE, L.settings.dialog.livePreview, keywords = "sample welcome chat") {
            FlowRow(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.Center) {
                Text(L.settings.dialog.livePreview, Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                    style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                listOf(false to L.common.chat, true to L.settings.eta.empty).forEach { (empty, label) ->
                    val selected = welcome == empty
                    Box(Modifier.heightIn(min = 48.dp).clip(CircleShape)
                        .selectable(selected, role = Role.RadioButton) {
                            welcome = empty
                            scope.launch { revealSample() }
                        }
                        .padding(3.dp), contentAlignment = Alignment.Center) {
                        Text(label, Modifier.background(if (selected) colors.primaryContainer else colors.surfaceContainer,
                            CircleShape).padding(horizontal = 14.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant)
                    }
                }
            }
        }
        SettingsGroupLabel(L.settings.eta.look)
        SettingsRowGroup(listOf(
            SettingsRowItem(Icons.Outlined.Palette, colors.primary, SettingsSection.THEMES.title,
                modeSummary(mode)) { open(SettingsSection.THEMES) },
            SettingsRowItem(Icons.Outlined.FormatSize, colors.primary, SettingsSection.TEXT_SIZE.title,
                L.settings.eta.sizes(percent(LocalAppFontScale.current), percent(chatScale))) { open(SettingsSection.TEXT_SIZE) },
            SettingsRowItem(Icons.Outlined.TextFields, colors.primary, SettingsSection.CUSTOM_FONTS.title,
                SettingsSection.CUSTOM_FONTS.subtitle) { open(SettingsSection.CUSTOM_FONTS) }
        ), colors.surfaceContainer)
        SettingsCardRow {
            SearchableSetting(SettingsSection.APPEARANCE, L.settings.eta.effects, hint = L.settings.eta.effectsHint,
                keywords = "glass blur liquid frosted solid") {
                SettingsSwitch(L.settings.eta.effects, available && ModernUi.effects, {
                    ModernUi.useEffects(it)
                    scope.launch { revealSample() }
                }, enabled = available, hint = if (available) L.settings.eta.effectsHint else L.settings.eta.unavailable)
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            SearchableSetting(SettingsSection.APPEARANCE, L.settings.modern.art, hint = L.settings.modern.artHint,
                keywords = "welcome diamond waves new chat") {
                SettingsSwitch(L.settings.modern.art, ModernUi.artwork, {
                    ModernUi.showArtwork(it)
                    welcome = true
                    scope.launch { revealSample() }
                }, hint = L.settings.modern.artHint)
            }
        }
        SettingsGroupLabel(L.settings.eta.companions)
        SettingsRowGroup(listOf(SettingsRowItem(Icons.Outlined.Pets, colors.primary, SettingsSection.PETS.title,
            if (pet.settings == null) null else if (!pet.enabled) L.common.off else pet.settings.displayName()) { open(SettingsSection.PETS) }), colors.surfaceContainer)
        TextButton(onClick = { open(SettingsSection.CHAT_NAVIGATION) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(L.settings.eta.customize)
        }
    }
}

/** A drawing and sample text only. Never compose a real conversation or editor here. */
@Composable
private fun ChatSample(scale: Float, welcome: Boolean) {
    val colors = LocalChatScheme.current.material
    val description = if (welcome) L.chat.screen.whatAreWeBuilding
        else L.settings.eta.sampleDescription(L.settings.eta.question, L.settings.eta.answer, L.settings.eta.code)
    Surface(shape = RoundedCornerShape(SettingsCorner), color = colors.surface, contentColor = colors.onSurface,
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description }) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassSample()
                Text(L.settings.eta.sampleProject, Modifier.weight(1f), style = ChatType.title)
                Icon(Icons.Outlined.MoreHoriz, null)
            }
            if (welcome) {
                Column(Modifier.fillMaxWidth().heightIn(min = 96.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {
                    if (ModernUi.artwork) Box(Modifier.height(72.dp).scale(.72f)) { NewChatEmblem() }
                    Text(L.chat.screen.whatAreWeBuilding, style = ChatType.title)
                }
            } else MessageSample(scale)
            Row(Modifier.fillMaxWidth().background(colors.surfaceContainer, RoundedCornerShape(24.dp))
                .padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(L.settings.eta.message, Modifier.weight(1f), color = colors.onSurfaceVariant, style = ChatType.editor)
                Icon(Icons.Outlined.ArrowUpward, null, tint = colors.primary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun GlassSample() {
    val colors = LocalChatScheme.current.material
    var visible by remember { mutableStateOf(false) }
    val page = if (visible && LocalChatLive.current) rememberPane(colors.surface) else null
    Box(Modifier.size(width = 64.dp, height = 40.dp).onGloballyPositioned { visible = !it.boundsInWindow().isEmpty }.clip(CircleShape), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize().capturePage(page)) {
            drawRect(colors.primaryContainer)
            repeat(9) { i ->
                val x = size.width * i / 7f
                drawLine(colors.primary.copy(alpha = .55f), Offset(x, 0f), Offset(x - size.height / 2, size.height), 4.dp.toPx())
            }
        }
        val lens = if (page == null) Modifier.background(colors.surfaceContainerHigh, CircleShape)
            else Modifier.livePanel(page, CircleShape)
        Icon(Icons.Outlined.Folder, null, Modifier.size(34.dp).then(lens).padding(7.dp), tint = colors.onSurface)
    }
}
