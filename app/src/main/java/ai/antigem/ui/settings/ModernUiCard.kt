package ai.antigem.ui.settings

import ai.antigem.ui.settings.components.*

import ai.antigem.i18n.L
import ai.antigem.theme.ModernUi
import ai.antigem.ui.settings.search.SearchableSetting
import ai.antigem.ui.settings.search.searchableSetting
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
internal fun ModernUiCard(cardBg: Color) {
    Surface(shape = RoundedCornerShape(SettingsCorner), color = cardBg) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                L.settings.modern.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                modifier = Modifier.searchableSetting(SettingsSection.APPEARANCE, L.settings.modern.title, keywords = "glass chat design")
                    .semantics { heading() }.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)
            )
            val available = ModernUi.effectsAvailable(androidx.compose.ui.platform.LocalView.current)
            SearchableSetting(SettingsSection.APPEARANCE, L.settings.eta.effects, hint = L.settings.eta.effectsHint, keywords = "glass blur liquid frosted solid") {
                SettingsSwitch(L.settings.eta.effects, available && ModernUi.effects, ModernUi::useEffects,
                    enabled = available, hint = if (available) L.settings.eta.effectsHint else L.settings.eta.unavailable)
            }
            SearchableSetting(SettingsSection.APPEARANCE, L.settings.modern.picker, keywords = "compact switch agents icon row") {
                SettingsChoice(
                    L.settings.modern.picker, ModernUi.compact,
                    listOf(true to L.settings.modern.compact, false to L.settings.modern.row), ModernUi::useCompactPicker
                )
            }
            SearchableSetting(SettingsSection.APPEARANCE, L.settings.modern.filterIcons, keywords = "sidebar agent filters color monochrome black white grayscale logos") {
                SettingsChoice(
                    L.settings.modern.filterIcons, ModernUi.monochromeFilters,
                    listOf(false to L.settings.modern.color, true to L.settings.modern.mono),
                    ModernUi::useMonochromeFilters
                )
            }
            SearchableSetting(SettingsSection.APPEARANCE, L.settings.modern.markers, keywords = "sessions drawer history logo icons names hide") {
                SettingsChoice(
                    L.settings.modern.markers, ModernUi.marker,
                    listOf(
                        ModernUi.Marker.MONO to L.settings.modern.mono,
                        ModernUi.Marker.COLOR to L.settings.modern.color,
                        ModernUi.Marker.NAME to L.settings.modern.names,
                        ModernUi.Marker.HIDDEN to L.settings.modern.hidden
                    ), ModernUi::chooseMarker
                )
            }
            SearchableSetting(SettingsSection.APPEARANCE, L.settings.modern.art, hint = L.settings.modern.artHint, keywords = "welcome diamond waves") {
                SettingsSwitch(L.settings.modern.art, ModernUi.artwork, ModernUi::showArtwork, hint = L.settings.modern.artHint)
            }
        }
    }
}
