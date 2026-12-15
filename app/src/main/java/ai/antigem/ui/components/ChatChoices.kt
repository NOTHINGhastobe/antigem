package ai.antigem.ui.components

import ai.antigem.domain.model.AiModel
import ai.antigem.i18n.L
import ai.antigem.domain.model.AgentKind
import ai.antigem.theme.ChatType
import ai.antigem.ui.claude.ControlChip
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.dp

/** Decide at the tap so changing the IME or rotating does not move an open picker to a new host. */
@Composable
private fun canFitChoices(): () -> Boolean {
    val density = LocalDensity.current
    val window = LocalWindowInfo.current
    val safe = WindowInsets.safeDrawing
    val direction = LocalLayoutDirection.current
    return {
        with(density) {
            window.containerSize.height - safe.getTop(this) - safe.getBottom(this) >= 220.dp.roundToPx() &&
                window.containerSize.width - safe.getLeft(this, direction) - safe.getRight(this, direction) >= 256.dp.roundToPx() &&
                fontScale <= 1.45f
        }
    }
}

internal class ComposerChoices(val model: ChatAnchor, val attach: ChatAnchor) {
    var modelOpen by mutableStateOf(false)
    var attachOpen by mutableStateOf(false)
}

internal val LocalComposerChoices = compositionLocalOf<ComposerChoices?> { null }

@Composable
internal fun ProvideComposerChoices(agent: AgentKind, content: @Composable () -> Unit) {
    val model = rememberChatAnchor(agent)
    val attach = rememberChatAnchor(agent)
    CompositionLocalProvider(LocalComposerChoices provides remember(model, attach) { ComposerChoices(model, attach) }, content = content)
}

@Composable
internal fun AttachButton(size: androidx.compose.ui.unit.Dp, openSheet: () -> Unit) {
    val choices = LocalComposerChoices.current
    val fits = canFitChoices()
    androidx.compose.material3.IconButton(
        onClick = { if (choices != null && fits()) choices.attachOpen = true else openSheet() },
        modifier = Modifier.size(size).then(if (choices == null) Modifier else Modifier.chatAnchor(choices.attach, size / 2))
    ) {
        Icon(Icons.Outlined.Add, L.components.chatInputBar.addAttachments, modifier = Modifier.size(21.dp).chatAnchorContent(choices?.attach))
    }
}

@Composable
internal fun ComposerMenus(
    model: AiModel,
    models: List<AiModel>,
    running: Boolean,
    onSelect: (String) -> Unit,
    openModels: () -> Unit,
    onPickImage: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickFile: () -> Unit,
    onPickFromFiles: () -> Unit
) {
    val choices = LocalComposerChoices.current ?: return
    val feedback = LocalHapticFeedback.current
    ChatDropdownMenu(
        choices.attach, choices.attachOpen, { choices.attachOpen = false },
        visual = { Icon(Icons.Outlined.Add, null, Modifier.size(21.dp)) }
    ) {
        fun pick(action: () -> Unit) {
            choices.attachOpen = false
            action()
        }
        ChatMenuRow(L.components.attachmentSelectorBottom.cameraPhoto, Icons.Outlined.PhotoCamera) { pick(onTakePhoto) }
        ChatMenuRow(L.components.attachmentSelectorBottom.photoImage, Icons.Outlined.Image) { pick(onPickImage) }
        ChatMenuRow(L.components.attachmentSelectorBottom.documentFile, Icons.Outlined.Description) { pick(onPickFile) }
        ChatMenuRow(L.components.attachmentSelectorBottom.fromFiles, Icons.Outlined.Folder) { pick(onPickFromFiles) }
    }
    ChatDropdownMenu(
        choices.model, choices.modelOpen, { choices.modelOpen = false },
        visual = { Text(model.displayName, style = ChatType.effort, maxLines = 1) }
    ) {
        if (running) {
            Text(L.models.modelSelectorBottom.waitForReply, modifier = Modifier.padding(16.dp))
        } else {
            models.forEach { option ->
                ChatMenuRow(option.displayName, active = option.id == model.id) {
                    choices.modelOpen = false
                    onSelect(option.id)
                    feedback.performHapticFeedback(HapticFeedbackType.Confirm)
                }
            }
        }
        ChatMenuDivider()
        ChatMenuRow(L.common.selectModel, Icons.Default.MoreHoriz) {
            choices.modelOpen = false
            openModels()
        }
    }
}

@Composable
internal fun modelClick(quickChoices: Boolean, openSheet: () -> Unit): () -> Unit {
    val choices = LocalComposerChoices.current
    val fits = canFitChoices()
    val feedback = LocalHapticFeedback.current
    return {
        feedback.performHapticFeedback(HapticFeedbackType.ContextClick)
        if (choices != null && quickChoices && fits()) choices.modelOpen = true else openSheet()
    }
}

/** Keep each agent's detailed sheet (descriptions, warnings, active model and provider rules). */
@Composable
internal fun <T> EffortControl(
    text: String,
    icon: ImageVector,
    color: Color,
    highlighted: Boolean,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    select: (T) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val anchor = rememberChatAnchor()
    var open by remember(anchor) { mutableStateOf(false) }
    val feedback = LocalHapticFeedback.current
    val fits = canFitChoices()
    ControlChip(
        text, modifier.chatAnchor(anchor, 14.dp), icon, color, highlighted,
        onClick = {
            feedback.performHapticFeedback(HapticFeedbackType.ContextClick)
            if (enabled && options.size in 1..8 && fits()) open = true else onClick()
        }
    )
    ChatDropdownMenu(
        anchor, open, { open = false },
        visual = { Text(text, style = ChatType.effort, color = color, maxLines = 1) }
    ) {
        if (!enabled) Text(L.models.modelSelectorBottom.waitForReply, modifier = Modifier.padding(16.dp))
        else options.forEach { option ->
            ChatMenuRow(label(option), active = option == selected) {
                open = false
                select(option)
                feedback.performHapticFeedback(HapticFeedbackType.Confirm)
            }
        }
        ChatMenuDivider()
        ChatMenuRow(L.common.options, Icons.Default.MoreHoriz) {
            open = false
            onClick()
        }
    }
}

/** Keep shared code blocks outside chat silent. Only a successful clipboard write confirms. */
@Composable
internal fun rememberChatCopy(): (String, CharSequence) -> Boolean {
    val context = LocalContext.current
    val feedback = if (LocalChatOverlays.current != null) LocalHapticFeedback.current else null
    return remember(context, feedback) {
        { label, text ->
            ai.antigem.data.clipboard.SafeClipboard.copy(context, label, text).also { copied ->
                if (copied) feedback?.performHapticFeedback(HapticFeedbackType.Confirm)
            }
        }
    }
}

@Composable
internal fun rememberChatConfirmation(): () -> Unit {
    val feedback = if (LocalChatOverlays.current != null) LocalHapticFeedback.current else null
    return { if (feedback != null) feedback.performHapticFeedback(HapticFeedbackType.Confirm) }
}
