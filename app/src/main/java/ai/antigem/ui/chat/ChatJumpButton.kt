// Scroll control adapted from Mangi-11/Eta 0fbbd4b, AgentChatBody.kt,
// 2026-12-15, GPL-3.0. Keep AntiGem's position, opacity and idle preferences.
package ai.antigem.ui.chat

import ai.antigem.data.preferences.JumpButtonPosition
import ai.antigem.data.preferences.JumpButtonSetting
import ai.antigem.i18n.L
import ai.antigem.ui.components.*
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.LayerOutsets
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ArrowDown
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter

@Composable
internal fun BoxScope.ChatJumpButton(
    listState: LazyListState,
    expanded: Boolean,
    onBottomAreaTopChanged: (Float?) -> Unit,
    onJump: () -> Unit
) {
    val config by JumpButtonSetting.config.collectAsState()
    val visible = listState.canScrollForward && !expanded
    val transition = updateTransition(visible, label = "Jump to latest")
    val opacity = transition.animateFloat(
        transitionSpec = { if (targetState) tween(160) else tween(100) }, label = "Jump opacity"
    ) { if (it) 1f else 0f }
    val scale = transition.animateFloat(
        transitionSpec = { if (targetState) tween(180) else tween(120) }, label = "Jump scale"
    ) { if (it) 1f else .84f }

    val alignment = jumpAlignment(config.position)
    // Report the top of the actual occupied area, including the configured gap.
    // With the jump hidden this zero-height box sits at the composer's top.
    val shown = transition.currentState || transition.targetState
    val side = if (config.position == JumpButtonPosition.CENTER) 0.dp else config.sideOffsetDp.dp
    val gap = if (ai.antigem.ui.components.LocalComposerChoices.current?.prompts?.arrowsOn == true) 60.dp else config.bottomOffsetDp.dp
    Box(
        Modifier.align(alignment)
            .onGloballyPositioned { if (!expanded) onBottomAreaTopChanged(it.localToRoot(Offset.Zero).y) }
            .padding(horizontal = side).padding(bottom = if (shown) gap else 0.dp)
    ) {
        if (shown) {
            val talkBack = LocalTalkBackOn.current
            var dimmed by remember { mutableStateOf(false) }
            val scrolling = listState.isScrollInProgress
            LaunchedEffect(visible, scrolling, config, talkBack) {
                dimmed = false
                if (visible && !scrolling && !talkBack && config.idleDelayMs > 0 && config.idleOpacity < 1f) {
                    delay(config.idleDelayMs)
                    dimmed = true
                }
            }
            val idle by animateFloatAsState(
                if (dimmed) config.idleOpacity else 1f, tween(if (dimmed) 220 else 90), label = "Idle opacity"
            )
            val shadow = GlassShadows.Regular
            val shadowOutsets = remember(shadow) {
                val reach = (shadow.radius / GlassDefaults.SourceDensity).dp
                val x = (shadow.offsetX / GlassDefaults.SourceDensity).dp
                val y = (shadow.offsetY / GlassDefaults.SourceDensity).dp
                LayerOutsets(
                    left = (reach - x).coerceAtLeast(0.dp), top = (reach - y).coerceAtLeast(0.dp),
                    right = (reach + x).coerceAtLeast(0.dp), bottom = (reach + y).coerceAtLeast(0.dp)
                )
            }
            val motion = Modifier.graphicsLayer {
                alpha = opacity.value * idle
                scaleX = scale.value
                scaleY = scale.value
                outsets = shadowOutsets
            }
            val arrow: @Composable () -> Unit = {
                Icon(
                    rememberSymbolPainter(MiuixIcons.Symbol.ArrowDown), L.chat.screen.jumpToBottom,
                    Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = .85f)
                )
            }
            val page = LocalChatPage.current
            if (page != null && config.defaultOpacity == 1f) {
                GlassIconButton(
                    onClick = { if (visible) onJump() }, backdrop = page, shadow = shadow,
                    material = top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults.buttonMaterial().adjustBlur(),
                    size = 40.dp, modifier = motion, content = arrow
                )
            } else {
                Box(
                    motion.size(40.dp).chatGlass(CircleShape, ChatSurface.FLOATING, config.defaultOpacity)
                        .clickable(enabled = visible, role = Role.Button, onClick = onJump),
                    contentAlignment = Alignment.Center
                ) { arrow() }
            }
        }
    }
}

internal fun jumpAlignment(position: JumpButtonPosition) = when (position) {
        JumpButtonPosition.LEFT -> androidx.compose.ui.AbsoluteAlignment.BottomLeft
        JumpButtonPosition.RIGHT -> androidx.compose.ui.AbsoluteAlignment.BottomRight
        JumpButtonPosition.CENTER -> Alignment.BottomCenter
    }
