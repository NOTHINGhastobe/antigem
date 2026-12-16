// Adapted from Mangi-11/Eta 0fbbd4b, AgentChatInputBar.kt, 2026-12-16, GPL-3.0.
package ai.antigem.ui.components

import ai.antigem.i18n.L
import ai.antigem.theme.ChatType
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.*

/** The page is captured under the footer fade. Keep the outer shadow out of any Surface clip. */
@Composable
internal fun Modifier.composerPanel(voice: Boolean, cancelling: Boolean): Modifier {
    val page = LocalChatPage.current
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < .5f
    val shape = remember { GlassShape(24.dp) }
    val width by animateDpAsState(if (voice) 1.dp else .5.dp, tween(160), label = "Voice rim width")
    val rim by animateColorAsState(
        when {
            cancelling -> colors.error.copy(alpha = .45f)
            voice -> colors.primary.copy(alpha = .38f)
            page != null -> Color.Transparent
            else -> colors.outline.copy(alpha = .5f)
        }, tween(180), label = "Voice rim"
    )
    if (page == null) {
        val fill = if (!dark && colors.surfaceContainer == colors.surface) Color(0xFFF5F6F8)
            else colors.surfaceContainer
        return clip(shape).background(fill).border(width, rim, shape)
    }
    return glassPanel(
        backdrop = page, shape = shape, style = GlassDefaults.style(dark),
        material = GlassMaterials.puredThinGlass(dark),
        stroke = GlassEdgeStrokes.forTheme(dark, GlassEdgeStrokes.SmallLight, GlassEdgeStrokes.SmallDark),
        shadow = GlassShadows.Regular, shading = false
    ).then(if (rim.alpha > 0f) Modifier.border(width, rim, shape) else Modifier)
}

@Composable
internal fun ComposerEditor(
    state: TextFieldState,
    hint: String,
    requester: FocusRequester,
    paste: Modifier,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    voice: Boolean,
    cancelling: Boolean,
    pickerVisible: Boolean,
    restoreEditor: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val talkBack = rememberTalkBackOn()
    val expandSize = if (talkBack) 48.dp else 32.dp
    var longDraft by remember(state) { mutableStateOf(false) }
    val expandSlot = expanded || longDraft
    val keyboard = LocalSoftwareKeyboardController.current
    val window = LocalWindowInfo.current
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    val chat = LocalChatKey.current
    var focused by remember { mutableStateOf(false) }
    var returnFocus by remember(chat) { mutableStateOf(false) }
    var reopenIme by remember(chat) { mutableStateOf(false) }
    // A searchable model menu can borrow the open IME. Remember the original
    // editor focus before its search field takes over, as for the attachment sheet.
    LaunchedEffect(chat, pickerVisible, restoreEditor) {
        if (!restoreEditor) {
            returnFocus = false
        } else if (pickerVisible) {
            returnFocus = focused
            reopenIme = ime.getBottom(density) > 0
        } else if (returnFocus) {
            returnFocus = false
            snapshotFlow { window.isWindowFocused }.first { it }
            withFrameNanos { }
            requester.requestFocus()
            if (reopenIme) keyboard?.show()
        }
    }

    Box(modifier.fillMaxWidth()) {
        BasicTextField(
            state = state,
            modifier = Modifier.fillMaxWidth()
                .then(if (expanded) Modifier.fillMaxHeight() else Modifier)
                .padding(end = if (expandSlot) expandSize else 0.dp)
                .focusRequester(requester).onFocusChanged { focused = it.isFocused }.then(paste),
            textStyle = ChatType.editor.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            lineLimits = if (expanded) TextFieldLineLimits.MultiLine()
                else TextFieldLineLimits.MultiLine(maxHeightInLines = 6),
            onTextLayout = { layout -> layout()?.let { longDraft = it.lineCount >= 3 } },
            decorator = { field ->
                // AntiGem's 120 dp baseline leaves 56 dp for the editor after the
                // 48 dp controls and 8 dp padding at both edges. Eta starts at 36 dp.
                Box(Modifier.fillMaxWidth().heightIn(min = maxOf(36.dp, 120.dp - 48.dp - 16.dp))
                    .padding(horizontal = 6.dp, vertical = 5.dp)) {
                    if (state.text.isEmpty()) {
                        val ink by animateColorAsState(
                            when {
                                cancelling -> colors.error
                                voice -> colors.primary
                                else -> colors.onSurfaceVariant
                            }, tween(150), label = "Voice hint"
                        )
                        Text(hint, style = ChatType.editor, color = ink)
                    }
                    field()
                }
            }
        )
        if (expandSlot) {
            IconButton(
                onClick = { onExpandedChange(!expanded) },
                modifier = Modifier.align(Alignment.TopEnd).size(expandSize)
            ) {
                Icon(
                    if (expanded) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                    if (expanded) L.components.chatInputBar.shrinkTheTextBox else L.components.chatInputBar.expandTheTextBox,
                    Modifier.size(18.dp), tint = colors.onSurfaceVariant
                )
            }
        }
    }
}
