package ai.antigem.ui.settings.chat

import ai.antigem.i18n.L
import ai.antigem.ui.settings.SettingsSection
import ai.antigem.ui.settings.search.searchableSetting
import ai.antigem.ui.components.LocalTalkBackOn
import ai.antigem.ui.components.a11yMinTouchTarget
import ai.antigem.ui.components.chatSymbolVector
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.icon.MiuixIcons
import ai.antigem.ui.settings.components.settingsScroll
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import top.yukonga.miuix.kmp.icon.symbol.ArrowDown
import kotlin.math.roundToInt

private fun formatJumpDelay(delayMs: Long): String = when {
    delayMs <= 0L -> L.common.never
    delayMs % 1000L == 0L -> L.settings.chrootSettingsScreens.ageSeconds(delayMs / 1000L)
    else -> L.settings.chrootSettingsScreens.ageSeconds(delayMs / 1000.0)
}

@Composable
internal fun JumpButtonPage(onDismiss: () -> Unit) {
    val config by ai.antigem.data.preferences.JumpButtonSetting.config.collectAsState()
    ai.antigem.ui.settings.search.searchDependency(
        config.position == ai.antigem.data.preferences.JumpButtonPosition.CENTER,
        "settings.dialog.jumpButtonPosition", L.settings.dialog.jumpButtonPosition
    ) { it == "settings.personal.edge" }
    var previewIdle by remember { mutableStateOf(false) }
    val idleFadeActive = config.idleOpacity < 1f && config.idleDelayMs > 0L
    val effectivePreviewIdle = previewIdle && idleFadeActive
    val previewAlpha by animateFloatAsState(
        targetValue = if (effectivePreviewIdle) config.idleOpacity else 1f,
        animationSpec = tween(160),
        label = "Jump preview alpha"
    )
    val defaultConfig = remember { ai.antigem.data.preferences.JumpButtonConfig() }

    Column(
        Modifier.fillMaxSize().settingsScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(L.settings.dialog.jumpToBottomButtonHint, style = MaterialTheme.typography.bodyMedium)
        // Live Preview
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = L.settings.dialog.livePreview,
                    modifier = Modifier.weight(1f).searchableSetting(SettingsSection.CHAT_JUMP, L.settings.dialog.livePreview),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(false to L.common.active, true to L.settings.dialog.jumpButtonIdle).forEach { (idleMode, label) ->
                        val enabled = !idleMode || idleFadeActive
                        val selected = effectivePreviewIdle == idleMode
                        Surface(
                            modifier = Modifier
                                .alpha(if (enabled) 1f else 0.4f)
                                .clip(RoundedCornerShape(6.dp))
                                .selectable(selected, enabled = enabled, role = Role.RadioButton) { previewIdle = idleMode },
                            shape = RoundedCornerShape(6.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
                            )
                        ) {
                            Text(
                                text = label,
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(108.dp)
                    ) {
                        // Sample chat lines behind the floating button so transparency & height are visible
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = L.settings.eta.answer,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.62f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                            )
                            Text(L.settings.eta.question, Modifier.align(Alignment.End), style = MaterialTheme.typography.bodySmall)
                            Text(L.settings.eta.answer, style = MaterialTheme.typography.bodySmall)
                            Text(L.settings.eta.code, style = MaterialTheme.typography.bodySmall)
                        }

                        val previewAlign = when (config.position) {
                            ai.antigem.data.preferences.JumpButtonPosition.LEFT ->
                                Modifier.align(androidx.compose.ui.AbsoluteAlignment.BottomLeft).absolutePadding(left = config.sideOffsetDp.dp, bottom = config.bottomOffsetDp.dp)
                            ai.antigem.data.preferences.JumpButtonPosition.CENTER ->
                                Modifier.align(Alignment.BottomCenter).padding(bottom = config.bottomOffsetDp.dp)
                            ai.antigem.data.preferences.JumpButtonPosition.RIGHT ->
                                Modifier.align(androidx.compose.ui.AbsoluteAlignment.BottomRight).absolutePadding(right = config.sideOffsetDp.dp, bottom = config.bottomOffsetDp.dp)
                        }
                        Surface(
                            modifier = previewAlign
                                .size(40.dp)
                                .graphicsLayer { alpha = previewAlpha },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceColorAtElevation(6.dp).copy(alpha = config.defaultOpacity),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = chatSymbolVector(MiuixIcons.Symbol.ArrowDown),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    // Simulated top edge of chat input bar
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.45f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f))
                        )
                    }
                }
            }
        }

        // Position: Left / Center / Right
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = L.settings.dialog.jumpButtonPosition,
                modifier = Modifier.searchableSetting(SettingsSection.CHAT_JUMP, L.settings.dialog.jumpButtonPosition),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val options = listOf(
                    ai.antigem.data.preferences.JumpButtonPosition.LEFT to L.settings.dialog.jumpButtonLeft,
                    ai.antigem.data.preferences.JumpButtonPosition.CENTER to L.settings.dialog.jumpButtonCenter,
                    ai.antigem.data.preferences.JumpButtonPosition.RIGHT to L.settings.dialog.jumpButtonRight
                )
                options.forEach { (pos, label) ->
                    val selected = config.position == pos
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .a11yMinTouchTarget(LocalTalkBackOn.current)
                            .clip(RoundedCornerShape(8.dp))
                            .selectable(selected = selected, role = Role.RadioButton) {
                                ai.antigem.data.preferences.JumpButtonSetting.update(config.copy(position = pos))
                            },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
                        )
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Distance from left/right edge (0..48 dp, 2 dp steps) when Left or Right is selected
        if (config.position != ai.antigem.data.preferences.JumpButtonPosition.CENTER) {
            val sideLabel = if (config.position == ai.antigem.data.preferences.JumpButtonPosition.LEFT) {
                L.settings.dialog.jumpButtonFromLeftEdge
            } else {
                L.settings.dialog.jumpButtonFromRightEdge
            }
            JumpSliderControl(
                modifier = Modifier.searchableSetting(SettingsSection.CHAT_JUMP, L.settings.personal.edge, keywords = "left right"),
                label = L.settings.personal.edge + " · " + sideLabel,
                valueText = L.settings.shell.distance(config.sideOffsetDp),
                value = config.sideOffsetDp.toFloat(),
                valueRange = 0f..48f,
                steps = 23,
                onValueChange = { v ->
                    val snapped = ((v / 2f).roundToInt() * 2).coerceIn(0, 48)
                    ai.antigem.data.preferences.JumpButtonSetting.update(config.copy(sideOffsetDp = snapped))
                }
            )
        }

        // Height above input (0..48 dp, 2 dp steps)
        JumpSliderControl(
            modifier = Modifier.searchableSetting(SettingsSection.CHAT_JUMP, L.settings.dialog.jumpButtonBottomGap),
            label = L.settings.dialog.jumpButtonBottomGap,
            valueText = L.settings.shell.distance(config.bottomOffsetDp),
            value = config.bottomOffsetDp.toFloat(),
            valueRange = 0f..48f,
            steps = 23,
            onValueChange = { v ->
                val snapped = ((v / 2f).roundToInt() * 2).coerceIn(0, 48)
                ai.antigem.data.preferences.JumpButtonSetting.update(config.copy(bottomOffsetDp = snapped))
            }
        )

        // Background opacity (50%..100%, 5% steps)
        JumpSliderControl(
            modifier = Modifier.searchableSetting(SettingsSection.CHAT_JUMP, L.settings.dialog.jumpButtonBackgroundOpacity),
            label = L.settings.dialog.jumpButtonBackgroundOpacity,
            valueText = L.settings.shell.percent((config.defaultOpacity * 100).roundToInt()),
            value = config.defaultOpacity,
            valueRange = 0.5f..1f,
            steps = 9,
            onValueChange = { v ->
                previewIdle = false
                val snapped = ((v * 20f).roundToInt() / 20f).coerceIn(0.5f, 1f)
                ai.antigem.data.preferences.JumpButtonSetting.update(config.copy(defaultOpacity = snapped))
            }
        )

        // Idle opacity (25%..100%, 5% steps)
        JumpSliderControl(
            modifier = Modifier.searchableSetting(SettingsSection.CHAT_JUMP, L.settings.dialog.jumpButtonIdleOpacity),
            label = L.settings.dialog.jumpButtonIdleOpacity,
            valueText = L.settings.shell.percent((config.idleOpacity * 100).roundToInt()),
            value = config.idleOpacity,
            valueRange = 0.25f..1f,
            steps = 14,
            onValueChange = { v ->
                val snapped = ((v * 20f).roundToInt() / 20f).coerceIn(0.25f, 1f)
                previewIdle = snapped < 1f && config.idleDelayMs > 0L
                ai.antigem.data.preferences.JumpButtonSetting.update(config.copy(idleOpacity = snapped))
            }
        )

        // Fade after delay (0 = Never, 0.5s..10s in 0.5s steps)
        val delayEnabled = config.idleOpacity < 1f
        val delayHalfSeconds = (config.idleDelayMs / 500L).toInt().coerceIn(0, 20)
        JumpSliderControl(
            modifier = Modifier.searchableSetting(SettingsSection.CHAT_JUMP, L.settings.dialog.jumpButtonFadeAfter),
            label = L.settings.dialog.jumpButtonFadeAfter,
            valueText = formatJumpDelay(config.idleDelayMs),
            value = delayHalfSeconds.toFloat(),
            valueRange = 0f..20f,
            steps = 19,
            enabled = delayEnabled,
            onValueChange = { v ->
                val units = v.roundToInt().coerceIn(0, 20)
                val ms = units * 500L
                if (ms == 0L) previewIdle = false
                ai.antigem.data.preferences.JumpButtonSetting.update(config.copy(idleDelayMs = ms))
            }
        )

        // Footer actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                modifier = Modifier.searchableSetting(SettingsSection.CHAT_JUMP, L.settings.dialog.reset),
                onClick = {
                    previewIdle = false
                    ai.antigem.data.preferences.JumpButtonSetting.reset()
                },
                enabled = config != defaultConfig,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(L.settings.dialog.reset, fontSize = 12.5.sp)
            }
            Button(
                onClick = onDismiss,
                modifier = Modifier.searchableSetting(SettingsSection.CHAT_JUMP, L.common.done),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
            ) {
                Text(L.common.done, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun JumpSliderControl(
    modifier: Modifier,
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}
