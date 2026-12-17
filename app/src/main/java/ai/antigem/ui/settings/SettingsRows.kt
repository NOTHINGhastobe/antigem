package ai.antigem.ui.settings

import ai.antigem.ui.settings.components.*
import ai.antigem.ui.settings.home.HomeChevron
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class SettingsRowItem(
    val icon: @Composable (Modifier) -> Unit,
    val tint: Color,
    val title: String,
    val value: String? = null,
    val valueColor: Color? = null,
    val id: String? = null,
    val onClick: () -> Unit
) {
    constructor(
        icon: ImageVector, tint: Color, title: String, value: String? = null, valueColor: Color? = null,
        id: String? = null, onClick: () -> Unit
    ) : this({ modifier -> Icon(icon, null, tint = tint, modifier = modifier) },
        tint, title, value, valueColor, id, onClick)
}

@Composable
fun SettingsRowList(
    groups: List<List<SettingsRowItem>>,
    cardBg: Color,
    modifier: Modifier = Modifier
) {
    SettingsList(modifier) {
        groups.filter { it.isNotEmpty() }.forEachIndexed { group, rows ->
            navigationGroup(group.toString(), rows, cardBg)
        }
    }
}

internal fun LazyListScope.navigationGroup(
    group: String, rows: List<SettingsRowItem>, color: Color, home: Boolean = false
) {
    itemsIndexed(rows, key = { index, row -> "nav:$group:${row.id ?: index}" },
        contentType = { _, _ -> "navigation" }) { index, item ->
        SettingsRow(item, index, rows.size, color, home)
        if (rows.size == 1) Spacer(Modifier.height(SettingsGap))
    }
}

/** Inline variant for short groups embedded in a legacy form. */
@Composable
fun SettingsRowGroup(items: List<SettingsRowItem>, cardBg: Color) {
    Column { items.forEachIndexed { i, item -> SettingsRow(item, i, items.size, cardBg) } }
}

@Composable
private fun SettingsRow(
    item: SettingsRowItem, index: Int, count: Int, color: Color, home: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val inset = 16.dp
    val iconSize = if (home) 24.dp else 32.dp
    val gap = if (home) 16.dp else 12.dp
    SettingsCardRow(
        index, count, color, separatorStart = inset + iconSize + gap,
        corner = if (home) 16.dp else SettingsCorner,
        separatorColor = if (home) scheme.onSurface.copy(alpha = .20f) else scheme.outlineVariant.copy(alpha = .55f)
    ) {
        Row(
            Modifier.fillMaxWidth().settingsFocusRing().clickable(role = Role.Button, onClick = item.onClick)
                .heightIn(min = if (home) 52.dp else 56.dp)
                .padding(horizontal = inset, vertical = if (item.value.isNullOrBlank()) 12.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            if (home) item.icon(Modifier.size(iconSize))
            else SettingsTile(item.tint, Modifier.size(iconSize), item.icon)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.title, fontSize = 16.sp, lineHeight = 21.sp, letterSpacing = 0.sp,
                    fontWeight = FontWeight.Medium, color = scheme.onSurface)
                item.value?.takeIf(String::isNotBlank)?.let {
                    Text(it, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp,
                        color = item.valueColor ?: scheme.onSurfaceVariant)
                }
            }
            if (home) HomeChevron()
            else Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(20.dp),
                tint = scheme.onSurfaceVariant.copy(alpha = .72f))
        }
    }
}
