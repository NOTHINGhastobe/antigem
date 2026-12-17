// Adapted from Mangi-11/Eta 0fbbd4b, AgentAppShell.kt, TopBarButtons.kt,
// SymbolIcons.kt and ConversationPaneChrome.kt, 2026-12-15, GPL-3.0.
package ai.antigem.ui.components

import ai.antigem.i18n.L
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPress
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.NewMessage
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.symbol.toImageVector

@Composable
internal fun chatSymbolVector(symbol: VariableSymbol): ImageVector =
    remember(symbol) { symbol.toImageVector(weight = symbol.defaultWeight, defaultSize = 24.dp) }

@Composable
internal fun ChatCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalChatPage.current,
    size: Dp = GlassTopAppBarDefaults.ButtonSize,
    content: @Composable () -> Unit
) {
    if (backdrop != null) {
        GlassIconButton(onClick = onClick, backdrop = backdrop, material = GlassTopAppBarDefaults.buttonMaterial().adjustBlur(),
            size = size, modifier = modifier, content = content)
    } else {
        val interaction = remember { MutableInteractionSource() }
        Box(
            modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer)
                .border(.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = .5f), CircleShape)
                .glassPress(interaction)
                .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center
        ) { content() }
    }
}

@Composable
internal fun ChatSymbolButton(
    symbol: VariableSymbol,
    label: String,
    onClick: () -> Unit,
    backdrop: Backdrop? = LocalChatPage.current,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    anchor: ChatAnchor? = null
) {
    ChatCircleButton(
        onClick = onClick,
        backdrop = backdrop,
        modifier = if (anchor == null) Modifier else Modifier.chatAnchor(anchor, GlassTopAppBarDefaults.ButtonSize / 2)
    ) {
        Icon(
            rememberSymbolPainter(symbol), label,
            Modifier.size(28.dp).chatAnchorContent(anchor), tint = tint
        )
    }
}

@Composable
internal fun ChatDrawerButton(
    label: String,
    onClick: () -> Unit,
    backdrop: Backdrop? = LocalChatPage.current,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    ChatCircleButton(onClick = onClick, backdrop = backdrop) {
        Icon(Icons.Default.Menu, label, Modifier.size(28.dp), tint = tint)
    }
}

@Composable
internal fun NewChatButton(onClick: () -> Unit, backdrop: Backdrop? = LocalChatPage.current) {
    ChatSymbolButton(MiuixIcons.Symbol.NewMessage, L.chat.screen.newChat, onClick, backdrop)
}
