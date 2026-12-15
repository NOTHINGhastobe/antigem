package ai.antigem.ui.settings

import ai.antigem.i18n.L
import ai.antigem.theme.ModernUi
import ai.antigem.ui.settings.search.SearchableSetting
import ai.antigem.ui.settings.search.searchableSetting
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import ai.antigem.ui.components.ChatDropdownMenu
import ai.antigem.ui.components.ChatMenuRow
import ai.antigem.ui.components.chatAnchor
import ai.antigem.ui.components.chatAnchorValue
import ai.antigem.ui.components.rememberChatAnchor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun ModernUiCard(cardBg: Color, cardBorder: BorderStroke) {
    val feedback = LocalHapticFeedback.current
    Surface(shape = RoundedCornerShape(14.dp), color = cardBg, border = cardBorder) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                L.settings.modern.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                modifier = Modifier.searchableSetting(SettingsSection.APPEARANCE, L.settings.modern.title, keywords = "glass chat design")
                    .semantics { heading() }.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)
            )
            val available = ModernUi.effectsAvailable(androidx.compose.ui.platform.LocalView.current)
            SearchableSetting(SettingsSection.APPEARANCE, L.settings.eta.effects, hint = L.settings.eta.effectsHint, keywords = "glass blur liquid frosted solid") {
                AppearanceSwitch(L.settings.eta.effects, available && ModernUi.effects, ModernUi::useEffects,
                    enabled = available, hint = if (available) L.settings.eta.effectsHint else L.settings.eta.unavailable)
            }
            SearchableSetting(SettingsSection.APPEARANCE, L.settings.modern.picker, keywords = "compact switch agents icon row") {
                AppearanceChoice(
                    L.settings.modern.picker, ModernUi.compact,
                    listOf(true to L.settings.modern.compact, false to L.settings.modern.row), ModernUi::useCompactPicker
                )
            }
            SearchableSetting(SettingsSection.APPEARANCE, L.settings.modern.filterIcons, keywords = "sidebar agent filters color monochrome black white grayscale logos") {
                AppearanceChoice(
                    L.settings.modern.filterIcons, ModernUi.monochromeFilters,
                    listOf(false to L.settings.modern.color, true to L.settings.modern.mono),
                    ModernUi::useMonochromeFilters
                )
            }
            SearchableSetting(SettingsSection.APPEARANCE, L.settings.modern.markers, keywords = "sessions drawer history logo icons names hide") {
                AppearanceChoice(
                    L.settings.modern.markers, ModernUi.marker,
                    listOf(
                        ModernUi.Marker.MONO to L.settings.modern.mono,
                        ModernUi.Marker.COLOR to L.settings.modern.color,
                        ModernUi.Marker.NAME to L.settings.modern.names,
                        ModernUi.Marker.HIDDEN to L.settings.modern.hidden
                    ), ModernUi::chooseMarker
                )
            }
            Row(
                Modifier.searchableSetting(SettingsSection.APPEARANCE, L.settings.modern.art, hint = L.settings.modern.artHint, keywords = "welcome diamond waves")
                    .fillMaxWidth().toggleable(ModernUi.artwork, role = Role.Switch, onValueChange = {
                        ModernUi.showArtwork(it)
                        feedback.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    })
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(L.settings.modern.art, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(L.settings.modern.artHint, fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = ModernUi.artwork, onCheckedChange = null)
            }
        }
    }
}

@Composable
internal fun <T> AppearanceChoice(title: String, value: T, options: List<Pair<T, String>>, onChoose: (T) -> Unit) {
    val anchor = rememberChatAnchor(title)
    val feedback = LocalHapticFeedback.current
    var open by remember(anchor) { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().chatAnchor(anchor, valueRow = true).clickable(role = Role.Button) {
            if (!open) {
                open = true
                feedback.performHapticFeedback(HapticFeedbackType.ContextClick)
            }
        }.heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, Modifier.weight(1f).padding(end = 8.dp), fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Row(Modifier.weight(1f, fill = false).chatAnchorValue(anchor), verticalAlignment = Alignment.CenterVertically) {
            Text(options.first { it.first == value }.second, Modifier.weight(1f, fill = false),
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Icon(Icons.Default.KeyboardArrowDown, null, Modifier.size(18.dp))
        }
        ChatDropdownMenu(anchor, open, { open = false }, valueRow = true) {
            options.forEach { (item, label) ->
                ChatMenuRow(label, active = item == value) {
                    open = false
                    onChoose(item)
                    feedback.performHapticFeedback(HapticFeedbackType.Confirm)
                }
            }
        }
    }
}
