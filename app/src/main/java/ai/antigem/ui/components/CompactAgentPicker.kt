package ai.antigem.ui.components

import ai.antigem.domain.model.AgentKind
import ai.antigem.i18n.L
import ai.antigem.ui.jarvis.Cyan
import ai.antigem.ui.jarvis.JarvisBotIcon
import ai.antigem.ui.teams.TeamsAccent
import ai.antigem.ui.teams.TeamsEmblemIcon
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private class AgentChoice(
    val name: String,
    val active: Boolean,
    val logo: @Composable (Int) -> Unit,
    val status: String? = null,
    val dot: Color? = null,
    val pick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CompactAgentPicker(
    selected: AgentKind,
    agents: List<AgentKind>,
    statusColors: Map<AgentKind, Color>,
    statusLabels: Map<AgentKind, String>,
    teamsSelected: Boolean,
    onSelect: (AgentKind) -> Unit,
    onNewJarvisChat: (() -> Unit)?,
    onOpenTeams: (() -> Unit)?,
    modifier: Modifier
) {
    val choices = buildList {
        agents.forEach { agent ->
            add(AgentChoice(
                agent.label(), selected == agent && !teamsSelected,
                { AgentLogo(agent, Modifier.size(it.dp)) },
                statusLabels[agent], statusColors[agent]
            ) { onSelect(agent) })
        }
        if (onNewJarvisChat != null) {
            add(AgentChoice(L.common.jarvis, false, { JarvisBotIcon(it.dp, Cyan) }, pick = onNewJarvisChat))
        }
        if (onOpenTeams != null) {
            add(AgentChoice(L.common.teams, teamsSelected, { TeamsEmblemIcon(it.dp, TeamsAccent) }, pick = onOpenTeams))
        }
    }
    val current = choices.firstOrNull { it.active } ?: choices.firstOrNull() ?: return
    var open by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val latest by rememberUpdatedState(choices)
    var railWidth by remember { mutableIntStateOf(0) }
    var dragging by remember(agents, choices.size) { mutableStateOf(false) }
    var hover by remember { mutableIntStateOf(-1) }
    val canSwitch = choices.size > 1
    val slide = if (!canSwitch || LocalTalkBackOn.current) Modifier else {
        Modifier.pointerInput(agents, choices.size, rtl) {
            detectDragGesturesAfterLongPress(
                onDragStart = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    hover = -1
                    dragging = true
                },
                onDrag = { change, _ ->
                    // The trigger and the strip share a center. Lifting outside cancels the switch.
                    val x = change.position.x + (railWidth - size.width) / 2f
                    hover = if (x < 0f || x >= railWidth || change.position.y !in -size.height.toFloat()..size.height * 2f) -1
                    else {
                        val index = (x * latest.size / railWidth).toInt()
                        if (rtl) latest.lastIndex - index else index
                    }
                },
                onDragCancel = { dragging = false },
                onDragEnd = {
                    dragging = false
                    latest.getOrNull(hover)?.pick?.invoke()
                }
            )
        }
    }
    Box(
        modifier.widthIn(max = (choices.size * 54).coerceAtLeast(224).dp).fillMaxWidth()
            .onSizeChanged { railWidth = it.width },
        contentAlignment = Alignment.Center
    ) {
        val label = L.chat.screen.chooseAgent
        Row(
            Modifier.alpha(if (dragging) 0f else 1f).then(slide)
                .then(if (canSwitch) Modifier.clickable(role = Role.Button, onClickLabel = label) { if (!dragging) open = true } else Modifier)
                .heightIn(min = 48.dp).padding(vertical = 6.dp)
                .chatGlass(CircleShape).padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            current.logo(19)
            Text(current.name, Modifier.weight(1f, fill = false), fontSize = 13.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
            if (canSwitch) Icon(Icons.Default.KeyboardArrowDown, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (dragging) {
            Row(Modifier.fillMaxWidth().chatGlass(CircleShape).height(46.dp)) {
                choices.forEachIndexed { index, choice ->
                    val over = hover == index
                    Box(
                        Modifier.weight(1f).fillMaxHeight()
                            .background(if (over) MaterialTheme.colorScheme.primary.copy(alpha = .21f) else Color.Transparent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) { choice.logo(if (over) 25 else 20) }
                }
            }
        }
    }
    if (open && canSwitch) {
        ChatPickerSheet(onDismissRequest = { open = false }) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(L.chat.screen.chooseAgent, Modifier.weight(1f).semantics { heading() },
                        fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    IconButton(onClick = { open = false }) { Icon(Icons.Default.Close, L.common.close, Modifier.size(19.dp)) }
                }
                choices.forEach { choice ->
                    val color = MaterialTheme.colorScheme.primary
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(if (choice.active) color.copy(alpha = .12f) else Color.Transparent)
                            .clickable(role = Role.Button) { open = false; choice.pick() }
                            .semantics { this.selected = choice.active }
                            .heightIn(min = 54.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        choice.logo(23)
                        Column(Modifier.weight(1f)) {
                            Text(choice.name, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            if (!choice.status.isNullOrBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    choice.dot?.let { Box(Modifier.size(6.dp).background(it, CircleShape)) }
                                    Text(choice.status, fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        if (choice.active) Icon(Icons.Default.Check, null, Modifier.size(18.dp), tint = color)
                    }
                }
                if (!LocalTalkBackOn.current) Text(
                    L.chat.screen.slideToChoose, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 12.dp, top = 12.dp)
                )
            }
        }
    }
}
