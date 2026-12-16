package ai.antigem.ui.settings

import ai.antigem.i18n.L
import ai.antigem.theme.Accent
import ai.antigem.theme.Palette
import ai.antigem.theme.ThemeManager
import ai.antigem.theme.label
import ai.antigem.ui.settings.search.SearchableSetting
import ai.antigem.ui.settings.search.LocalSettingsSearchNav
import ai.antigem.ui.settings.search.searchTarget
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Shared by Themes, Appearance (the search destination), onboarding and the drawer. */
@Composable
internal fun ThemeGallery(cardBg: Color) {
    val state = ThemeManager.appearance
    Surface(shape = RoundedCornerShape(14.dp), color = cardBg) {
        Column(Modifier.fillMaxWidth()) {
            // A search for a hidden choice leads to the switch that reveals it.
            val target = LocalSettingsSearchNav.current?.target?.title
            val reveal = !state.monet && target != null && target in listOf(L.settings.eta.palette, L.settings.eta.accent, L.settings.eta.black)
            SearchableSetting(SettingsSection.APPEARANCE, L.settings.eta.monet, keywords = "dynamic colors material you") {
                Box(if (reveal && target != null) Modifier.searchTarget(SettingsSection.APPEARANCE, target) else Modifier) {
                    AppearanceSwitch(L.settings.eta.monet, state.monet,
                        { ThemeManager.update(state.copy(monet = it)) }, hint = ThemeManager.current.name)
                }
            }
            if (state.monet) {
                SearchableSetting(SettingsSection.APPEARANCE, L.settings.eta.palette, keywords = "monet tonal spot monochrome cmf") {
                    AppearanceChoice(L.settings.eta.palette, state.palette, Palette.entries.map { it to it.label }) {
                        ThemeManager.update(state.copy(palette = it))
                    }
                }
                SearchableSetting(SettingsSection.APPEARANCE, L.settings.eta.accent, keywords = "monet seed color") {
                    AppearanceChoice(L.settings.eta.accent, state.accent, Accent.entries.map { it to it.label }) {
                        ThemeManager.update(state.copy(accent = it))
                    }
                }
                SearchableSetting(SettingsSection.APPEARANCE, L.settings.eta.black, keywords = "monet amoled oled") {
                    AppearanceSwitch(L.settings.eta.black, state.pureBlack,
                        { ThemeManager.update(state.copy(pureBlack = it)) })
                }
            }
        }
    }
}

@Composable
internal fun AppearanceSwitch(
    title: String, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true, hint: String? = null
) {
    val feedback = LocalHapticFeedback.current
    Row(
        Modifier.fillMaxWidth().toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = {
            onChange(it)
            feedback.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
        })
            .heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            if (hint != null) Text(hint, fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, enabled = enabled, onCheckedChange = null)
    }
}
