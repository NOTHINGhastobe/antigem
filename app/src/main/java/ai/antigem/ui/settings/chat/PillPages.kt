package ai.antigem.ui.settings.chat

import ai.antigem.data.preferences.AuthPreferences
import ai.antigem.i18n.L
import ai.antigem.ui.components.floatingSwitcherHandleIcon
import ai.antigem.ui.settings.*
import ai.antigem.ui.settings.SettingsSection.*
import ai.antigem.ui.settings.components.*
import ai.antigem.ui.settings.home.DirectoryLinks
import ai.antigem.ui.settings.search.SearchableSetting
import ai.antigem.ui.settings.search.searchableSetting
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt

@Composable
internal fun FloatingPillsSubScreen(
    floatingSwitcherOrientation: String,
    floatingSwitcherItems: List<String>,
    floatingSwitcherAutoCollapseSec: Int,
    floatingSwitcherHandleIcon: String,
    section: SettingsSection,
    open: (SettingsSection) -> Unit,
    onSetFloatingSwitcherOrientation: (String) -> Unit,
    onSetFloatingSwitcherHandleIcon: (String) -> Unit,
    onSetFloatingSwitcherItems: (List<String>) -> Unit,
    onSetFloatingSwitcherAutoCollapseSec: (Int) -> Unit,
    onResetFloatingSwitcherPosition: () -> Unit
) {
    val iconPanelInUse = rememberPageOverviewMode() != "SWITCHER"
    val isEdgeHandle = rememberFloatingSwitcherStyle().equals("RIGHT_EDGE", ignoreCase = true)

    val netcapOn by ai.antigem.data.netcap.NetcapFeature.active.collectAsState()
    ai.antigem.ui.settings.search.searchDependency(section == PILL_PAGES && !netcapOn,
        "settings.dialog.customizeIconsOrder", L.settings.dialog.customizeIconsOrder) { it == "netcap.ui.switcherLabel" }
    val visible = floatingSwitcherItems.filter { it != "network" || netcapOn }
    Column(Modifier.fillMaxSize().settingsScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        var resetCount by remember { mutableIntStateOf(0) }
        key(resetCount) {
            PillCanvas(section, floatingSwitcherHandleIcon, visible, isEdgeHandle, floatingSwitcherOrientation, resetCount > 0)
        }
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                when (section) {
                    PILL_HANDLE -> {
                        SwitcherStyleAndSizeOptions(handleIcon = floatingSwitcherHandleIcon)
                        if (!isEdgeHandle) {
                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                            Spacer(modifier = Modifier.height(14.dp))

                            // Collapsed Pill Icon Selector (only applies to the floating pill style, not the right-edge handle)
                            Text(
                                text = L.settings.dialog.collapsedIcon,
                                modifier = Modifier.searchableSetting(
                                    SettingsSection.PILL_HANDLE, L.settings.dialog.collapsedIcon, hint = L.settings.dialog.theIconOnTheSmallHandle,
                                    keywords = "switcher handle pill symbol"
                                ),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = L.settings.dialog.theIconOnTheSmallHandle,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            val handleIcons = ai.antigem.ui.components.FloatingSwitcherHandleIcons
                            val selectedHandleIcon = handleIcons.firstOrNull { it.first == floatingSwitcherHandleIcon }?.first
                                ?: handleIcons.first().first
                            handleIcons.chunked(4).forEach { rowIcons ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowIcons.forEach { (iconId, icon) ->
                                        val isSelected = iconId == selectedHandleIcon
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onSetFloatingSwitcherHandleIcon(iconId) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = iconId.replaceFirstChar { it.uppercase() },
                                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                    repeat(4 - rowIcons.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }
                        }
                        if (iconPanelInUse) {
                            SearchableSetting(SettingsSection.PILL_HANDLE, L.settings.dialog.layoutOrientation,
                                keywords = "switcher vertical horizontal direction") {
                                SettingsChoice(L.settings.dialog.layoutOrientation, floatingSwitcherOrientation.uppercase(),
                                    listOf("VERTICAL" to L.settings.dialog.vertical, "HORIZONTAL" to L.settings.dialog.horizontal),
                                    onSetFloatingSwitcherOrientation)
                            }
                            SearchableSetting(SettingsSection.PILL_HANDLE, L.settings.dialog.autoCollapseTimeout,
                                hint = L.settings.dialog.automaticallyCollapsesIntoASmallHandle, keywords = "timeout never") {
                                SettingsChoice(L.settings.dialog.autoCollapseTimeout, floatingSwitcherAutoCollapseSec,
                                    listOf(0, 3, 5, 10, 15).map {
                                        it to if (it == 0) L.common.never else L.settings.chrootSettingsScreens.ageSeconds(it)
                                    }, onSetFloatingSwitcherAutoCollapseSec)
                            }
                        } else {
                            Text(L.settings.personal.panel, Modifier.padding(vertical = 12.dp))
                            DirectoryLinks(PILL_OVERVIEW to Icons.Outlined.Dashboard, open = open)
                            ai.antigem.ui.settings.search.searchDependency(true, "settings.switcherOverviewSettings.pillStyle",
                                L.settings.switcherOverviewSettings.pillStyle) {
                                it == "settings.dialog.layoutOrientation" || it == "settings.dialog.autoCollapseTimeout"
                            }
                        }
                    }
                    PILL_OVERVIEW -> SwitcherPageOverviewOptions()
                    PILL_POSITION -> {
                        SwitcherBehaviorAndLockOptions()
                        OutlinedButton(
                            onClick = {
                                resetCount++
                                onResetFloatingSwitcherPosition()
                            },
                            modifier = Modifier.searchableSetting(
                                SettingsSection.PILL_POSITION, L.settings.dialog.resetScreenPositionToRightCenter, keywords = "switcher pill move back"
                            ).fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(L.settings.dialog.resetScreenPositionToRightCenter, fontSize = 12.sp)
                        }
                    }
                    PILL_PAGES -> {
                        Text(
                            text = L.settings.dialog.customizeIconsOrder,
                            modifier = Modifier.searchableSetting(
                                SettingsSection.PILL_PAGES, L.settings.dialog.customizeIconsOrder, keywords = "switcher reorder hide pages items"
                            ),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        // Network only while the Network Interceptor is on (Settings → Network Interceptor)
                        val allAvailable = listOf("chat", "ide", "terminal", "browser", "notes", "files", "run", "private", "teams", "network")
                            .filter { it != "network" || netcapOn }

                        fun save(updated: List<String>) {
                            val next = updated.toMutableList()
                            // An unavailable page retains its saved slot while the rest are edited.
                            if (!netcapOn && "network" in floatingSwitcherItems) {
                                next.add(floatingSwitcherItems.indexOf("network").coerceAtMost(next.size), "network")
                            }
                            onSetFloatingSwitcherItems(next)
                        }
                        (visible + allAvailable.filterNot { it in visible }).forEach { itemId ->
                            val itemLabel = when (itemId) {
                                "chat" -> L.common.chat
                                "ide" -> L.settings.dialog.ideCodeEditor
                                "terminal" -> L.common.terminal
                                "browser" -> L.settings.dialog.webBrowser
                                "notes" -> L.common.notesToDos
                                "files" -> L.settings.dialog.filesFileExplorer
                                "run" -> L.settings.dialog.runBuildRunCommands
                                "private" -> L.privateSpace.settings.switcherLabel
                                "network" -> L.netcap.ui.switcherLabel
                                "teams" -> L.common.teams
                                else -> itemId
                            }
                            val target = when (itemId) {
                                "chat" -> Modifier.searchableSetting(SettingsSection.PILL_PAGES, L.common.chat)
                                "ide" -> Modifier.searchableSetting(SettingsSection.PILL_PAGES, L.settings.dialog.ideCodeEditor)
                                "terminal" -> Modifier.searchableSetting(SettingsSection.PILL_PAGES, L.common.terminal)
                                "browser" -> Modifier.searchableSetting(SettingsSection.PILL_PAGES, L.settings.dialog.webBrowser)
                                "notes" -> Modifier.searchableSetting(SettingsSection.PILL_PAGES, L.common.notesToDos)
                                "files" -> Modifier.searchableSetting(SettingsSection.PILL_PAGES, L.settings.dialog.filesFileExplorer)
                                "run" -> Modifier.searchableSetting(SettingsSection.PILL_PAGES, L.settings.dialog.runBuildRunCommands)
                                "private" -> Modifier.searchableSetting(SettingsSection.PILL_PAGES, L.privateSpace.settings.switcherLabel)
                                "network" -> Modifier.searchableSetting(SettingsSection.PILL_PAGES, L.netcap.ui.switcherLabel)
                                "teams" -> Modifier.searchableSetting(SettingsSection.PILL_PAGES, L.common.teams)
                                else -> Modifier
                            }
                            key(itemId) {
                                PageRow(itemId, itemLabel, visible, target, ::save)
                            }
                        }
                    }
                    else -> Unit
                }
            }
        }
    }
}

internal fun pillPageIcon(itemId: String) = when (itemId) {
    "chat" -> Icons.Outlined.ChatBubbleOutline
    "ide" -> Icons.Outlined.Code
    "terminal" -> Icons.Outlined.Terminal
    "browser" -> Icons.Outlined.Language
    "notes" -> Icons.Outlined.EditNote
    "files" -> Icons.Outlined.FolderOpen
    "run" -> Icons.Outlined.PlayCircle
    "private" -> Icons.Outlined.Shield
    "network" -> Icons.Outlined.SwapVert
    "teams" -> Icons.Outlined.Groups
    else -> Icons.Outlined.ChatBubbleOutline
}

@Composable
private fun PageRow(id: String, title: String, items: List<String>, modifier: Modifier, save: (List<String>) -> Unit) {
    val index = items.indexOf(id)
    val enabled = index >= 0
    var height by remember { mutableIntStateOf(1) }
    var dy by remember(items) { mutableFloatStateOf(0f) }
    val commit by rememberUpdatedState(save)
    fun move(to: Int): Boolean {
        if (!enabled || index == to || to !in items.indices) return false
        commit(items.toMutableList().apply { removeAt(index); add(to, id) })
        return true
    }
    val up = L.settings.dialog.moveUp
    val down = L.settings.dialog.moveDown
    Row(modifier.fillMaxWidth().onSizeChanged { height = it.height }.zIndex(if (dy == 0f) 0f else 1f)
        .graphicsLayer { translationY = dy }
        .background(if (dy != 0f) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent),
        verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).semantics {
            customActions = buildList {
                if (index > 0) add(CustomAccessibilityAction(up) { move(index - 1) })
                if (enabled && index < items.lastIndex) add(CustomAccessibilityAction(down) { move(index + 1) })
            }
        }.toggleable(enabled, enabled = !enabled || items.size > 1, role = Role.Checkbox) { checked ->
            save(if (checked) items + id else items - id)
        }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(enabled, null, Modifier.padding(end = 8.dp))
            Icon(pillPageIcon(id), null, Modifier.size(18.dp))
            Text(title, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodyMedium)
        }
        if (enabled && items.size > 1) {
            Icon(Icons.Outlined.DragHandle, L.settings.personal.move,
                Modifier.size(48.dp).pointerInput(items, id) {
                    detectDragGestures(
                        onDragCancel = { dy = 0f },
                        onDragEnd = {
                            move((index + (dy / height).roundToInt()).coerceIn(items.indices))
                            dy = 0f
                        }
                    ) { change, delta ->
                        change.consume()
                        dy = (dy + delta.y).coerceIn(-index * height.toFloat(), (items.lastIndex - index) * height.toFloat())
                    }
                }.padding(12.dp))
        }
    }
}

@Composable
private fun PillCanvas(section: SettingsSection, handle: String, pages: List<String>, edge: Boolean, orientation: String, reset: Boolean) {
    val context = LocalContext.current
    val prefs = remember(context) { AuthPreferences(context) }
    val layout by prefs.pageOverviewLayout.collectAsState(initial = prefs.getPageOverviewLayoutSync())
    val locked by prefs.floatingSwitcherLocked.collectAsState(initial = prefs.getFloatingSwitcherLockedSync())
    val preventMove = section == PILL_POSITION && locked
    val scale by prefs.floatingSwitcherScale.collectAsState(initial = prefs.getFloatingSwitcherScaleSync())
    val edgeScale by prefs.floatingSwitcherEdgeHandleScale.collectAsState(initial = prefs.getFloatingSwitcherEdgeHandleScaleSync())
    // Drag only the illustration. Reset is the sole action here that changes live coordinates.
    val initial = remember(prefs, reset) {
        if (section == PILL_POSITION && !reset) prefs.getFloatingSwitcherPositionSync() else 1f to .5f
    }
    var x by remember(edge) { mutableFloatStateOf(if (edge) 1f else initial.first.coerceIn(0f, 1f)) }
    var y by remember { mutableFloatStateOf(initial.second.coerceIn(0f, 1f)) }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(132.dp).padding(12.dp)) {
            val icons = pages.take(if (section == PILL_OVERVIEW) 4 else 6)
            if (section == PILL_OVERVIEW) {
                val columns = when (layout) { "LIST" -> 1; "FIT" -> 4; else -> 2 }
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    icons.chunked(columns).forEach { row ->
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            row.forEach { id ->
                                Box(Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.surface,
                                    RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                                    Icon(pillPageIcon(id), null, Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            } else {
                if (section == PILL_PAGES || section == PILL_HANDLE) {
                    if (orientation.equals("VERTICAL", true) && section == PILL_HANDLE) {
                        Column { icons.take(4).forEach { Icon(pillPageIcon(it), null, Modifier.size(24.dp)) } }
                    } else Row { icons.forEach { Icon(pillPageIcon(it), null, Modifier.size(24.dp)) } }
                } else {
                    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth(.75f).height(24.dp)
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)))
                }
                val width = constraints.maxWidth
                val height = constraints.maxHeight
                val handleWidth = if (edge) 20.dp else 44.dp * scale
                val handleHeight = if (edge) 48.dp * edgeScale else handleWidth
                Box(Modifier.align(androidx.compose.ui.AbsoluteAlignment.TopLeft)
                    .absoluteOffset {
                        IntOffset(((width - handleWidth.roundToPx()).coerceAtLeast(0) * x).roundToInt(),
                            ((height - handleHeight.roundToPx()).coerceAtLeast(0) * y).roundToInt())
                    }
                    .size(handleWidth, handleHeight)
                    .clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primaryContainer)
                    .pointerInput(width, height, edge, preventMove) {
                        if (preventMove) return@pointerInput
                        detectDragGestures { change, delta ->
                            change.consume()
                            if (!edge) x = (x + delta.x / (width - size.width).coerceAtLeast(1)).coerceIn(0f, 1f)
                            y = (y + delta.y / (height - size.height).coerceAtLeast(1)).coerceIn(0f, 1f)
                        }
                    }, contentAlignment = Alignment.Center) {
                    Icon(if (preventMove) Icons.Outlined.Lock else if (edge) Icons.Outlined.ChevronLeft else floatingSwitcherHandleIcon(handle), null,
                        Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
    }
}
