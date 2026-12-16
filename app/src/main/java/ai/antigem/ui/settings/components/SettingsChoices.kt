package ai.antigem.ui.settings.components

import ai.antigem.i18n.L
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SettingsSwitch(
    title: String, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true, hint: String? = null
) {
    val feedback = LocalHapticFeedback.current
    Row(
        Modifier.fillMaxWidth().settingsFocusRing().toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = {
            onChange(it)
            feedback.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
        })
            .heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontSize = 16.sp, lineHeight = 21.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Medium)
            if (hint != null) Text(hint, fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, enabled = enabled, onCheckedChange = null)
    }
}

@Composable
internal fun <T> SettingsChoice(title: String, value: T, options: List<Pair<T, String>>, onChoose: (T) -> Unit) {
    val anchor = rememberChatAnchor(title)
    val visible = ai.antigem.ui.settings.LocalSettingsPresented.current
    val sheet = inSettingsPage() && options.size > 6
    val feedback = LocalHapticFeedback.current
    var open by remember(anchor) { mutableStateOf(false) }
    var restoreFocus by remember(anchor) { mutableStateOf(false) }
    LaunchedEffect(open, visible) {
        if (sheet && open) restoreFocus = true
        if (!open && restoreFocus) {
            restoreFocus = false
            withFrameNanos { }
            if (visible && anchor.attached) anchor.focus.requestFocus()
        }
    }
    Row(
        Modifier.fillMaxWidth().chatAnchor(anchor, valueRow = true).settingsFocusRing().clickable(role = Role.Button) {
            if (!open) {
                open = true
                feedback.performHapticFeedback(HapticFeedbackType.ContextClick)
            }
        }.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, Modifier.weight(1f).padding(end = 8.dp), fontSize = 16.sp, lineHeight = 21.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Medium)
        Row(Modifier.weight(1f, fill = false).chatAnchorValue(anchor), verticalAlignment = Alignment.CenterVertically) {
            Text(options.firstOrNull { it.first == value }?.second ?: L.common.loading, Modifier.weight(1f, fill = false),
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Icon(Icons.Default.KeyboardArrowDown, null, Modifier.size(18.dp))
        }
        LaunchedEffect(visible) { if (!visible) open = false }
        if (sheet && open && visible) {
            SettingsChoiceSheet(title, value, options, onDismiss = { open = false }) {
                open = false
                onChoose(it)
                feedback.performHapticFeedback(HapticFeedbackType.Confirm)
            }
        } else ChatDropdownMenu(anchor, open && visible && !sheet, { open = false }, valueRow = true) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> SettingsChoiceSheet(
    title: String,
    value: T,
    options: List<Pair<T, String>>,
    onDismiss: () -> Unit,
    onChoose: (T) -> Unit
) {
    SettingsSheet(onDismiss) {
        SettingsGroupLabel(title)
        androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().imePadding()) {
            items(options.size, key = { it }, contentType = { "choice" }) { index ->
                val (item, label) = options[index]
                ChatMenuRow(label, active = value == item) { onChoose(item) }
            }
        }
    }
}
