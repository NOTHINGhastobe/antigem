package ai.antigem.ui.drawer

import ai.antigem.domain.model.AgentKind
import ai.antigem.i18n.L
import ai.antigem.theme.ModernUi
import ai.antigem.ui.components.AgentLogo
import ai.antigem.ui.components.LocalTalkBackOn
import ai.antigem.ui.components.a11yMinTouchTarget
import ai.antigem.ui.components.accent
import ai.antigem.ui.components.label
import ai.antigem.ui.jarvis.Cyan
import ai.antigem.ui.jarvis.JarvisBotIcon
import ai.antigem.ui.teams.TeamsAccent
import ai.antigem.ui.teams.TeamsEmblemIcon
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChatHistoryFilters(
    agents: List<AgentKind>,
    selectedAgent: AgentKind?,
    jarvisEnabled: Boolean,
    jarvisSelected: Boolean,
    onSelectAgent: (AgentKind?) -> Unit,
    onSelectJarvis: () -> Unit,
    teamsEnabled: Boolean = false,
    teamsSelected: Boolean = false,
    teamsHasUnread: Boolean = false,
    onSelectTeams: () -> Unit = {}
) {
    // Filter icons and repeated session labels have independent appearance preferences.
    val mono = ModernUi.monochromeFilters
    val neutral = if (MaterialTheme.colorScheme.surface.luminance() < .2f) Color.White else Color.Black
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).selectableGroup(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        ChatFilterIcon(
            label = L.drawer.chatHistoryDrawer.allChats,
            selected = !jarvisSelected && !teamsSelected && selectedAgent == null,
            accent = if (mono) neutral else MaterialTheme.colorScheme.primary,
            onClick = { onSelectAgent(null) }
        ) {
            Text(
                L.drawer.chatHistoryDrawer.all,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                color = if (mono) neutral else MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1
            )
        }
        agents.forEach { agent ->
            ChatFilterIcon(
                label = agent.label(),
                selected = !jarvisSelected && !teamsSelected && selectedAgent == agent,
                accent = if (mono) neutral else agent.accent(),
                onClick = { onSelectAgent(agent) }
            ) {
                AgentLogo(agent, Modifier.size(18.dp), monochrome = mono)
            }
        }
        if (jarvisEnabled) {
            ChatFilterIcon(
                label = L.common.jarvis,
                selected = jarvisSelected,
                accent = if (mono) neutral else Cyan,
                onClick = onSelectJarvis
            ) {
                // Jarvis can use a custom picture that ignores the robot's tint.
                val icon = if (mono) {
                    val grey = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
                    Modifier.graphicsLayer { colorFilter = grey }
                } else Modifier
                JarvisBotIcon(19.dp, modifier = icon)
            }
        }
        if (teamsEnabled) {
            ChatFilterIcon(
                label = L.common.teams,
                selected = teamsSelected,
                accent = if (mono) neutral else TeamsAccent,
                badgeDot = teamsHasUnread && !teamsSelected,
                onClick = onSelectTeams
            ) {
                TeamsEmblemIcon(18.dp, if (mono) neutral else TeamsAccent)
            }
        }
    }
}

@Composable
private fun ChatFilterIcon(
    label: String,
    selected: Boolean,
    accent: Color,
    badgeDot: Boolean = false,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .a11yMinTouchTarget(LocalTalkBackOn.current)
            .sizeIn(minWidth = 36.dp, minHeight = 34.dp)
            .clip(RoundedCornerShape(10.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        icon()
        if (selected) {
            Spacer(
                Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .size(width = 16.dp, height = 2.dp)
                    .background(accent, CircleShape)
            )
        }
        if (badgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-4).dp, y = 4.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
        }
    }
}
