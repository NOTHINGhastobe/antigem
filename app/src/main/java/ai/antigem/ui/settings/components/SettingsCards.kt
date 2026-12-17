package ai.antigem.ui.settings.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val SettingsGap = 12.dp
internal val SettingsCorner = 18.dp

@Composable
internal fun Modifier.settingsFocusRing(): Modifier {
    val focus = remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary
    return onFocusChanged { focus.value = it.isFocused }.drawWithContent {
        drawContent()
        if (focus.value) drawRoundRect(accent, cornerRadius = CornerRadius(12.dp.toPx()), style = Stroke(3.dp.toPx()))
    }
}

@Composable
internal fun SettingsTile(tint: Color, modifier: Modifier, icon: @Composable (Modifier) -> Unit) {
    Box(
        modifier.background(tint.copy(alpha = .12f), RoundedCornerShape(9.dp)),
        contentAlignment = Alignment.Center
    ) { icon(Modifier.size(20.dp)) }
}

@Composable
internal fun SettingsGroupLabel(title: String) {
    Text(title, Modifier.semantics { heading() }.padding(horizontal = 16.dp, vertical = 10.dp),
        fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = .15.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Each item owns its own fill and clipping, so neither end of a group needs to be mounted. */
@Composable
internal fun SettingsCardRow(
    index: Int = 0,
    count: Int = 1,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    separatorStart: Dp = 16.dp,
    corner: Dp = SettingsCorner,
    separatorColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .55f),
    content: @Composable () -> Unit
) {
    val top = if (index == 0) corner else 0.dp
    val bottom = if (index == count - 1) corner else 0.dp
    val shape = RoundedCornerShape(top, top, bottom, bottom)
    Column(Modifier.fillMaxWidth().padding(bottom = if (index == count - 1 && count > 1) SettingsGap else 0.dp)
        .clip(shape).background(color)) {
        if (index > 0) HorizontalDivider(Modifier.padding(start = separatorStart, end = 16.dp), thickness = .5.dp,
            color = separatorColor)
        content()
    }
}
