package ai.antigem.ui.components

import android.graphics.Rect
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Keep Material's popup positioning, scrolling, Back handling and keyboard navigation. */
@Composable
internal fun ChatDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier.widthIn(min = 210.dp, max = 300.dp).chatGlass(shape, ChatSurface.FLOATING),
        shape = shape,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        content = content
    )
}

/**
 * The parent Box must contain only the pressed row. Measure just while the menu is open.
 * Material tries below, then above. Cap the menu to the larger space so it can scroll
 * instead of falling back to a position over the anchor.
 */
@Composable
internal fun BoxScope.ChatContextMenu(
    agentLabel: String,
    icon: @Composable () -> Unit,
    onDismiss: () -> Unit,
    actions: @Composable () -> Unit
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val frame = remember { Rect() }
    var limit by remember { mutableStateOf<DpSize?>(null) }
    Spacer(Modifier.matchParentSize().onGloballyPositioned { row ->
        view.getWindowVisibleDisplayFrame(frame)
        val top = row.positionInWindow().y
        val below = frame.height() - top - row.size.height
        limit = with(density) {
            // Allow for Material's 48 dp vertical menu margin and pixel rounding.
            val available = maxOf(top, below).toDp() - 49.dp
            DpSize(row.size.width.toDp(), available.coerceAtLeast(48.dp))
        }
    })
    val bounds = limit ?: return
    val showAgent = bounds.height >= 112.dp
    ChatDropdownMenu(
        expanded = true,
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = bounds.width).heightIn(max = bounds.height)
            .padding(vertical = if (showAgent) 4.dp else 0.dp)
    ) {
        // The pressed row supplies the title. In short windows give the space to the actions.
        if (showAgent) {
            Row(
                Modifier.padding(horizontal = 18.dp, vertical = 5.dp)
                    .semantics(mergeDescendants = true) { heading() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                icon()
                Text(
                    agentLabel, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ChatMenuDivider()
        }
        actions()
    }
}

@Composable
internal fun ChatMenuDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp),
        thickness = .5.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .13f)
    )
}

@Composable
internal fun ChatMenuRow(
    label: String,
    icon: ImageVector,
    danger: Boolean = false,
    active: Boolean = false,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val accent = when {
        danger -> colors.error
        active -> colors.primary
        else -> null
    }
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .a11yMinTouchTarget(LocalTalkBackOn.current).heightIn(min = 44.dp)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            label, Modifier.weight(1f), fontSize = 14.sp, lineHeight = 19.sp,
            color = accent ?: colors.onSurface
        )
        Icon(icon, null, Modifier.size(19.dp), tint = accent ?: colors.onSurfaceVariant)
    }
}
