package ai.antigem.desktop.shell

import ai.antigem.data.agent.codex.*
import ai.antigem.data.agent.opencode.a
import ai.antigem.data.agent.opencode.o
import ai.antigem.data.agent.opencode.str
import ai.antigem.data.agent.queue.QueuePause
import ai.antigem.data.remote.dto.AskQuestionResponseItemDto
import ai.antigem.desktop.render.DesktopConversationExporter
import ai.antigem.desktop.render.DesktopFileLinkDialog
import ai.antigem.desktop.render.DesktopFullOutputDialog
import ai.antigem.desktop.render.DesktopMarkdownBlocks
import ai.antigem.desktop.render.DesktopMarkdownDocDialog
import ai.antigem.desktop.render.DesktopMarkdownImageView
import ai.antigem.desktop.render.DesktopRichToolOutputBody
import ai.antigem.desktop.render.DesktopSafeUriHandler
import ai.antigem.desktop.render.LocalDesktopBlockedLinkObserver
import ai.antigem.desktop.render.LocalDesktopExternalUrlOpener
import ai.antigem.desktop.render.LocalDesktopMediaContext
import ai.antigem.desktop.session.DesktopCodexController
import ai.antigem.desktop.session.DesktopCodexSnapshot
import ai.antigem.desktop.theme.ChatTextScaleScope
import ai.antigem.domain.model.*
import ai.antigem.i18n.L
import ai.antigem.i18n.L.desktopCodex as C
import ai.antigem.theme.AppColors
import ai.antigem.theme.ChatMono
import ai.antigem.theme.ChatType
import ai.antigem.theme.EtaSurface
import ai.antigem.theme.LocalChatScheme
import ai.antigem.theme.LocalChatType
import ai.antigem.ui.agents.AgentStatusDot
import ai.antigem.ui.chat.insertComposerText
import ai.antigem.ui.chat.replyQuote
import ai.antigem.ui.components.StopGenerationDialog
import ai.antigem.ui.components.formatCost
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import kotlinx.coroutines.flow.distinctUntilChanged
import ai.antigem.ui.components.AgentLogo
import ai.antigem.ui.components.ChatActionIcons
import ai.antigem.ui.components.FileLinkHandler
import ai.antigem.ui.components.LocalChatWorkspace
import ai.antigem.ui.components.LocalFileLinkHandler
import ai.antigem.ui.components.WaveDivider
import ai.antigem.ui.components.messagePanel
import ai.antigem.ui.components.shortPath
import ai.antigem.ui.components.uiSurfacePanel
import ai.antigem.ui.foundation.LocalUiSelectionHost
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** The feed shares windowing with Android. Thread controls and the editor remain desktop-owned. */
@Composable
internal fun CodexWorkspacePanel(controller: DesktopCodexController, parent: java.awt.Component? = null) {
    // The live editor owns the text and selection. A journal acknowledgement alone must not redraw the feed.
    val panel = remember(controller) {
        controller.state.distinctUntilChanged { old, new ->
            old.editor?.message?.attachments == new.editor?.message?.attachments &&
                old.copy(editor = new.editor, savedDrafts = new.savedDrafts) == new
        }
    }
    val snapshot by panel.collectAsState(controller.state.value)
    if (!snapshot.open) return

    val chatScheme = LocalChatScheme.current
    val externalOpener = LocalDesktopExternalUrlOpener.current
    val selectionHost = LocalUiSelectionHost.current
    var inspectedFileLink by remember { mutableStateOf<String?>(null) }
    var previewMarkdownDoc by remember { mutableStateOf<Pair<String, String>?>(null) }
    var fullToolOutput by remember(snapshot.input) { mutableStateOf<Pair<String, String>?>(null) }
    var blockedLinkNotice by remember { mutableStateOf<String?>(null) }
    var exportedCopied by remember(snapshot.currentConversation?.id, snapshot.messages.size) { mutableStateOf(false) }

    val activeWorkspaceUri = snapshot.currentConversation?.workspaceUri?.takeIf { it.isNotBlank() }
        ?: snapshot.selectedWorkspace?.path
    val fileLinkHandler = remember(controller) {
        FileLinkHandler(
            onOpenFile = { inspectedFileLink = it },
            onShowDetails = { inspectedFileLink = it },
            onOpenConversation = { controller.selectConversation(it) },
        )
    }
    val safeUriHandler = remember(externalOpener, fileLinkHandler) {
        DesktopSafeUriHandler(
            externalOpener = externalOpener,
            fileLinkHandler = fileLinkHandler,
            onBlocked = { _, reason -> blockedLinkNotice = reason },
        )
    }

    EtaSurface(chatScheme) {
        val colors = MaterialTheme.colorScheme
        val panelShape = RoundedCornerShape(16.dp)
        Box(Modifier.fillMaxWidth().uiSurfacePanel(panelShape, backdrop = null)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AgentLogo(AgentKind.CODEX, Modifier.size(22.dp), background = AppColors.card)
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(L.common.codex, style = ChatType.title, color = colors.onSurface)
                            AgentStatusDot(
                                colors = listOf(
                                    when {
                                        snapshot.sessionReady -> AppColors.success
                                        snapshot.probing -> AppColors.warning
                                        else -> AppColors.danger
                                    }
                                ),
                                size = 8.dp,
                                pulsing = snapshot.probing || snapshot.isStreaming,
                            )
                        }
                        val subtitle = buildList {
                            add(snapshot.codexState.label)
                            snapshot.account?.email?.takeIf { it.isNotBlank() }?.let { add(it) }
                                ?: snapshot.account?.type?.takeIf { it.isNotBlank() }?.let { add(it) }
                        }.joinToString("  ·  ")
                        Text(subtitle, color = colors.onSurfaceVariant, style = ChatType.project)
                    }
                    OutlinedButton(onClick = controller::retryConnections) { Text(C.refresh) }
                    TextButton(onClick = controller::closePanel) { Text(C.close) }
                }

                if (snapshot.disabled) {
                    Text(C.disabled, color = colors.error)
                    return@Column
                }
                if (snapshot.probing) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    return@Column
                }
                snapshot.storageProblem?.let {
                    Text("${C.storageProblem} (${it.name})", color = colors.error)
                }
                snapshot.sessionError?.let {
                    Text(it, color = colors.error)
                }
                if (!snapshot.sessionReady) {
                    snapshot.status?.error?.takeIf { it.isNotBlank() }?.let {
                        Text(it, color = colors.error)
                    }
                    if (snapshot.codexState == CodexState.SIGNED_OUT) {
                        Text(C.signedOutHint, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(onClick = controller::retryConnections) { Text(L.desktopAttach.retry) }
                    return@Column
                }

                CodexControlsBar(snapshot, controller)
                snapshot.pendingProviderSwitch?.let { sw ->
                    Surface(shape = RoundedCornerShape(12.dp), color = colors.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(L.codex.providers.switchProviderInThisChat, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                            Text(
                                L.codex.providers.thisChatRunsOnFromMovingIt(sw.fromLabel, sw.toLabel),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = controller::startNewChatWithPendingModel) { Text(L.codex.providers.startANewChatWithIt) }
                                OutlinedButton(onClick = controller::confirmProviderSwitch) { Text(L.codex.providers.moveThisChat) }
                                TextButton(onClick = controller::cancelProviderSwitch) { Text(L.common.cancel) }
                            }
                        }
                    }
                }

                WaveDivider(C.threads)

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.width(240.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(C.threads, style = ChatType.section, color = colors.onSurface, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = controller::newChat) { Text(C.newChat) }
                        }
                        val unsent = snapshot.savedDrafts.filter { it.local != null }
                        if (unsent.isNotEmpty()) {
                            Text(C.drafts, color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                            unsent.forEach { draft ->
                                val selected = snapshot.currentConversation?.id == draft.id
                                OutlinedButton(
                                    onClick = { controller.selectConversation(draft.id) },
                                    modifier = Modifier.fillMaxWidth(),
                                    border = if (selected) BorderStroke(1.5.dp, colors.primary) else ButtonDefaults.outlinedButtonBorder(enabled = true),
                                ) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Text(draft.local?.title ?: C.newChat, maxLines = 1)
                                        draft.message?.text?.takeIf { it.isNotBlank() }?.let {
                                            Text(it.take(40), color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                        snapshot.conversations.forEach { conv ->
                            val selected = snapshot.currentConversation?.id == conv.id
                            OutlinedButton(
                                onClick = { controller.selectConversation(conv.id) },
                                modifier = Modifier.fillMaxWidth(),
                                border = if (selected) BorderStroke(1.5.dp, colors.primary) else ButtonDefaults.outlinedButtonBorder(enabled = true),
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text((if (conv.isRunning) "● " else "") + conv.title, maxLines = 1)
                                    conv.workspaceUri.removePrefix("file://").takeIf { it.isNotBlank() }?.let { path ->
                                        Text(path.substringAfterLast('/'), color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val current = snapshot.currentConversation
                        if (current == null) {
                            Text(C.emptyThread, color = colors.onSurfaceVariant)
                        } else {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(current.title, style = ChatType.title, color = colors.onSurface, modifier = Modifier.weight(1f))
                                if (snapshot.messages.isNotEmpty() && snapshot.editor?.local == null &&
                                    !snapshot.isStreaming && snapshot.queueView == null && !current.readOnly) {
                                    TextButton({ controller.fork(snapshot) }) { Text(C.fork) }
                                }
                                if (snapshot.messages.isNotEmpty()) {
                                    TextButton(
                                        onClick = {
                                            val md = DesktopConversationExporter.exportMarkdown(
                                                title = current.title,
                                                conversationId = current.id,
                                                messages = snapshot.messages,
                                            )
                                            exportedCopied = selectionHost.copyText(current.title, md)
                                        }
                                    ) {
                                        Text(if (exportedCopied) L.common.copied else L.desktopRender.exportMarkdown)
                                    }
                                }
                            }
                            if (snapshot.isLoadingConversation) LinearProgressIndicator(Modifier.fillMaxWidth())
                            snapshot.conversationError?.let { error ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(error, Modifier.weight(1f), color = colors.error)
                                    TextButton({ selectionHost.copyText(C.threads, error) }) { Text(L.common.copy) }
                                }
                            }
                            if (snapshot.isStreaming) Text(C.working, style = ChatType.subtitle, color = colors.primary)
                            snapshot.notice?.let { Text(it, color = AppColors.warning, style = MaterialTheme.typography.bodySmall) }
                            blockedLinkNotice?.let { notice ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        "${L.desktopRender.blockedLink}: $notice",
                                        color = colors.error,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = { blockedLinkNotice = null }) { Text(L.common.close) }
                                }
                            }

                            ChatTextScaleScope {
                                CompositionLocalProvider(
                                    LocalChatType provides ChatType.answer,
                                    LocalChatWorkspace provides activeWorkspaceUri,
                                    LocalFileLinkHandler provides fileLinkHandler,
                                    LocalDesktopMediaContext provides snapshot.mediaContext,
                                    LocalDesktopBlockedLinkObserver provides { _, reason -> blockedLinkNotice = reason },
                                    LocalUriHandler provides safeUriHandler,
                                ) {
                                    val owner = snapshot.feedOwner
                                    DesktopChatFeed(
                                        owner, snapshot.feed, snapshot.hasOlderHistory,
                                        busy = snapshot.isStreaming || snapshot.pendingApprovals.isNotEmpty(),
                                        loadOlder = { controller.loadOlder(owner, current.id) },
                                        trim = { controller.trimFeed(owner, current.id) },
                                        loadFailed = snapshot.conversationError != null,
                                    ) { row, actions, readOnly ->
                                        MessageCard(
                                            row = row,
                                            actions = actions,
                                            readOnly = readOnly,
                                            snapshot = snapshot,
                                            canRetry = !snapshot.isStreaming && snapshot.queueView == null,
                                            controller = controller,
                                            owner = owner,
                                            onOpenFullOutput = { title, output -> fullToolOutput = title to output },
                                        )
                                    }
                                }
                            }

                            if (snapshot.pendingApprovals.isNotEmpty()) {
                                key(snapshot.feedOwner, current.id) {
                                    ApprovalsPanel(snapshot, controller)
                                }
                            }

                            key(snapshot.input) {
                                QueuePanel(snapshot, controller)
                                ComposerPanel(snapshot, controller, parent)
                            }
                        }
                        snapshot.lastToast?.let {
                            Text(it, color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }

    inspectedFileLink?.let { link ->
        DesktopFileLinkDialog(
            rawLink = link,
            workspaceUri = activeWorkspaceUri,
            onDismiss = { inspectedFileLink = null },
            onPreviewMarkdown = { path, content -> previewMarkdownDoc = path to content },
        )
    }
    previewMarkdownDoc?.let { (path, content) ->
        DesktopMarkdownDocDialog(
            title = shortPath(path, activeWorkspaceUri),
            markdown = content,
            onDismiss = { previewMarkdownDoc = null },
        )
    }
    fullToolOutput?.let { (title, output) ->
        DesktopFullOutputDialog(
            title = title,
            output = output,
            onDismiss = { fullToolOutput = null },
        )
    }
}

@Composable
private fun CodexControlsBar(snapshot: DesktopCodexSnapshot, controller: DesktopCodexController) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DropdownChoice(
            label = C.workspace,
            current = snapshot.selectedWorkspace?.name ?: C.noWorkspace,
            options = listOf<Pair<String, () -> Unit>>(C.noWorkspace to { controller.selectWorkspace(null) }) +
                snapshot.projects.map { p -> p.name to { controller.selectWorkspace(p) } },
        )
        val modelName = snapshot.availableModels.firstOrNull { it.id == snapshot.selectedModelId }?.displayName
            ?: snapshot.selectedModelId.ifBlank { L.common.default }
        DropdownChoice(
            label = C.model,
            current = modelName,
            options = snapshot.availableModels.map { m ->
                val label = if (m.baseName.isNotBlank()) "${m.displayName} · ${m.baseName}" else m.displayName
                label to { controller.selectModel(m.id) }
            },
        )
        if (snapshot.efforts.isNotEmpty()) {
            DropdownChoice(
                label = C.effort,
                current = snapshot.effort.ifBlank { L.common.default },
                options = snapshot.efforts.map { e -> e to { controller.selectEffort(e) } },
            )
        }
        DropdownChoice(
            label = C.approvals,
            current = snapshot.permissionMode,
            options = CodexPolicy.MODES.map { mode -> mode to { controller.setPermissionMode(mode) } },
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(snapshot.planMode, { controller.setPlanMode(it) })
            Text(C.planMode, style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
        }
        if (snapshot.planMode && snapshot.lastPlan != null && !snapshot.isStreaming) {
            OutlinedButton(onClick = { controller.implementPlan(snapshot) }) { Text(C.implementPlan) }
        }
    }
    snapshot.modelsError?.let { Text(it, color = colors.error, style = MaterialTheme.typography.labelSmall) }
}

@Composable
private fun DropdownChoice(label: String, current: String, options: List<Pair<String, () -> Unit>>) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { if (options.isNotEmpty()) expanded = true }) {
            Text("$label: $current", maxLines = 1)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (text, action) ->
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = { expanded = false; action() },
                )
            }
        }
    }
}

@Composable
private fun MessageCard(
    row: DesktopMessageRow,
    actions: DesktopFeedInteractions,
    readOnly: Boolean,
    snapshot: DesktopCodexSnapshot,
    canRetry: Boolean,
    controller: DesktopCodexController,
    owner: Any,
    onOpenFullOutput: (title: String, output: String) -> Unit,
) {
    val msg = row.message
    val colors = MaterialTheme.colorScheme
    val selectionHost = LocalUiSelectionHost.current
    val workspace = LocalChatWorkspace.current
    val bg = if (msg.role == MessageRole.USER) AppColors.userBubble else colors.surfaceContainer
    val border = colors.onSurface.copy(alpha = 0.08f)
    val cleaned = row.copyableText
    var copied by remember(msg.id) { mutableStateOf(false) }
    var retry by remember(msg.id) { mutableStateOf<DesktopCodexSnapshot?>(null) }
    retry?.let { shown ->
        ConfirmAction(C.retryReply, C.retryWarning, { retry = null }) { controller.regenerate(msg.id, shown) }
    }
    Column(
        Modifier.fillMaxWidth().messagePanel(bg, border).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val roleLabel = when (msg.role) {
                MessageRole.USER -> "You"
                MessageRole.ASSISTANT -> "Codex" + (msg.modelId?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: "")
                MessageRole.TOOL -> "Tool"
                MessageRole.SUMMARY -> "Summary"
                MessageRole.SYSTEM -> "System"
            }
            Text(
                roleLabel,
                fontWeight = FontWeight.SemiBold,
                style = ChatType.subtitle,
                color = colors.primary,
                modifier = Modifier.weight(1f),
            )
            if (msg.isStreaming) Text(L.desktopRender.streamingBadge, style = ChatType.subtitle, color = AppColors.warning)
            if (cleaned.isNotBlank()) {
                IconButton(
                    onClick = { copied = selectionHost.copyText("message", cleaned) },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        if (copied) ChatActionIcons.Check else ChatActionIcons.Copy,
                        contentDescription = L.common.copy,
                        modifier = Modifier.size(16.dp),
                        tint = colors.onSurfaceVariant,
                    )
                }
            }
            if (!readOnly && snapshot.currentConversation?.readOnly == false && !msg.isStreaming) {
                if (cleaned.isNotBlank()) TextButton({
                    snapshot.input?.let { input ->
                        controller.changeDraft(input, input.field.insertComposerText(replyQuote(cleaned)))
                        input.focusRequest++
                    }
                }) { Text(C.reply) }
                if (msg.role == MessageRole.USER && snapshot.input != null) {
                    val input = snapshot.input
                    val empty by remember(input) { derivedStateOf { input.field.text.isEmpty() && input.pending == null } }
                    TextButton({ controller.reuse(snapshot, msg) }, enabled = empty && snapshot.editor?.message?.attachments.isNullOrEmpty()) {
                        Text(C.reuse)
                    }
                }
            }
            if (!readOnly && snapshot.currentConversation?.readOnly == false && msg.role == MessageRole.ASSISTANT && !msg.isStreaming && canRetry) {
                IconButton(
                    onClick = { retry = snapshot },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        ChatActionIcons.Refresh,
                        contentDescription = C.retryReply,
                        modifier = Modifier.size(16.dp),
                        tint = colors.onSurfaceVariant,
                    )
                }
            }
        }

        if (msg.role == MessageRole.USER) {
            if (msg.attachments.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    msg.attachments.forEach { att ->
                        if (att.isImage) {
                            val src = att.localUri?.takeIf { it.isNotBlank() } ?: att.path
                            DesktopMarkdownImageView(
                                source = src,
                                alt = att.name,
                                base64 = att.base64,
                                mimeType = att.mimeType,
                                maxHeight = 220.dp,
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.surfaceContainerHigh,
                                border = BorderStroke(1.dp, colors.outlineVariant),
                            ) {
                                Text(
                                    text = att.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
            if (row.text.isNotBlank()) {
                Text(
                    row.text,
                    style = ChatType.user.copy(textDirection = TextDirection.Content),
                    color = colors.onSurface,
                )
            }
        } else if (row.blocks.isNotEmpty()) {
            DesktopMarkdownBlocks(
                blocks = row.blocks,
                messageKey = msg.id,
                uiState = actions.blocks,
                onOpenFullOutput = onOpenFullOutput,
                renderTool = { tc ->
                    if (tc.toolType == ToolType.ASK_CHOICE && tc.status == "AWAITING_CHOICE" && tc.questionnaire != null) {
                        if (!readOnly && snapshot.question?.key?.let { CodexTranscript.questionToolId(it) } == tc.id) QuestionCard(
                            snapshot,
                            tc,
                            tc.questionnaire!!,
                            controller,
                            actions.answers.getOrPut(snapshot.question.key) { QuestionDraft() },
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = AppColors.codeBg,
                            border = BorderStroke(1.dp, colors.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "${tc.name} [${tc.status}]  ${shortPath(tc.command, workspace)}",
                                    style = ChatType.answer.code.copy(textDirection = TextDirection.Ltr),
                                    color = AppColors.codeText,
                                )
                                DesktopToolOutput(tc, actions, readOnly, onOpenFullOutput) {
                                    controller.requestToolDetail(tc, owner, msg.conversationId)
                                }
                            }
                        }
                    }
                },
            )
        }

        msg.tokenUsage?.takeIf { it.totalTokens > 0 || it.costUsd != null }?.let { u ->
            Text(
                listOfNotNull(
                    "${C.tokens} ${u.totalTokens} (↑ ${u.promptTokens} ↓ ${u.outputTokens})",
                    u.reasoningTokens.takeIf { it > 0 }?.let { "${C.thinking} $it" },
                    u.costUsd?.let { "${C.cost} ${formatCost(it)}" },
                ).joinToString(" · "),
                color = colors.onSurfaceVariant,
                style = ChatType.subtitle,
            )
        }
    }
}

/** Fetch full output only on demand. An unsuccessful fetch can be retried or collapsed. */
@Composable
internal fun DesktopToolOutput(
    tool: ToolCall,
    actions: DesktopFeedInteractions,
    readOnly: Boolean,
    onOpenFullOutput: ((title: String, output: String) -> Unit)? = null,
    requestDetail: () -> Unit,
) {
    val expanded = actions.expanded[tool.id] == true
    DesktopRichToolOutputBody(
        tool = tool,
        expanded = expanded,
        readOnly = readOnly,
        onToggleExpanded = {
            if (expanded) actions.expanded.remove(tool.id) else actions.expanded[tool.id] = true
        },
        requestDetail = requestDetail,
        onOpenFullOutput = onOpenFullOutput,
    )
}

@Composable
internal fun QuestionCard(snapshot: DesktopCodexSnapshot, toolCall: ToolCall, q: ChoiceQuestionnaire, controller: DesktopCodexController, draft: QuestionDraft) {
    val colors = MaterialTheme.colorScheme
    val selected = draft.selected
    val custom = draft.custom
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = AppColors.warningContainer,
        border = BorderStroke(1.dp, AppColors.warning),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(q.title, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
            q.questions.forEach { item ->
                item.description?.let { Text(it, style = ChatType.subtitle, color = colors.onSurfaceVariant) }
                Text(item.prompt, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = colors.onSurface)
                val chosen = selected[item.id].orEmpty()
                item.options.forEach { opt ->
                    val on = opt.id in chosen
                    Row(Modifier.fillMaxWidth().heightIn(min = 40.dp)
                        .toggleable(on, role = Role.Checkbox) { checked ->
                            if (!item.isMultiSelect && checked) custom.remove(item.id)
                            selected[item.id] = if (item.isMultiSelect) {
                                if (checked) chosen + opt.id else chosen - opt.id
                            } else {
                                if (checked) setOf(opt.id) else emptySet()
                            }
                        }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(on, null)
                        Text(
                            opt.label + (opt.description?.let { " — $it" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurface,
                        )
                    }
                }
                if (item.allowCustomAnswer) {
                    OutlinedTextField(
                        value = custom[item.id].orEmpty(),
                        onValueChange = {
                            if (!item.isMultiSelect && it.isNotBlank()) selected.remove(item.id)
                            custom[item.id] = it
                        },
                        label = { Text(C.customAnswer) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = q.questions.all { selected[it.id].orEmpty().isNotEmpty() || !custom[it.id].isNullOrBlank() },
                    onClick = {
                    val responses = q.questions.map { item ->
                        AskQuestionResponseItemDto(
                            question = item.prompt,
                            selectedOptionIds = selected[item.id].orEmpty().toList(),
                            writeInResponse = custom[item.id]?.trim()?.takeIf { it.isNotBlank() },
                            isMultiSelect = if (item.isMultiSelect) true else null,
                        )
                    }
                    controller.submitChoices(toolCall, responses, snapshot)
                    snapshot.input?.focusRequest++
                }) { Text(C.submitAnswers) }
                TextButton(onClick = { controller.submitChoices(toolCall, null, snapshot) }) { Text(C.cancelQuestion) }
            }
        }
    }
}

@Composable
internal fun ApprovalsPanel(snapshot: DesktopCodexSnapshot, controller: DesktopCodexController) {
    val pending = snapshot.pendingApprovals
    val messages = snapshot.messages
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AppColors.warningContainer,
        border = BorderStroke(1.dp, AppColors.warning),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(C.pendingApprovals, fontWeight = FontWeight.SemiBold, color = AppColors.warning)
            pending.forEach { p ->
                var confirmingRule by remember(p) { mutableStateOf(false) }
                var note by remember(p) { mutableStateOf("") }
                val prm = p.params
                val tool = p.itemId?.let { CodexTranscript.safeId(it) }?.let { id ->
                    messages.asReversed().firstNotNullOfOrNull { m -> m.toolCalls.firstOrNull { it.id == id } }
                }
                val command = prm.str("command")?.let { CodexTranscript.unwrapShell(it) }
                    ?: prm.a("command")?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }?.joinToString(" ")
                    ?: tool?.command
                val rule = prm.a("proposedExecpolicyAmendment")?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val network = prm.o("networkApprovalContext")
                    val title = when (p.method) {
                        "item/commandExecution/requestApproval", "execCommandApproval" ->
                            if (network != null) L.codex.chatUi.allowNetworkAccess else L.common.runACommand
                        "item/fileChange/requestApproval", "applyPatchApproval" -> L.codex.chatUi.changeFiles
                        "item/permissions/requestApproval" -> L.codex.chatUi.grantMoreAccess
                        "mcpServer/elicitation/request" -> prm.str("title")
                            ?: L.codex.chatUi.nameAsks(prm.str("serverName") ?: L.codex.chatUi.anMcpServer)
                        else -> p.method
                    }
                    Text(title, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
                    network?.let { Text(listOfNotNull(it.str("protocol"), it.str("host")).joinToString(" "), fontFamily = ChatMono) }
                    prm.str("grantRoot")?.let { Text(L.codex.chatUi.writeAccessToValue(it), fontFamily = ChatMono) }
                    if (p.method == "mcpServer/elicitation/request") {
                        (prm.str("message") ?: prm.str("description"))?.let { Text(it) }
                        prm.str("url")?.let { Text(it, fontFamily = ChatMono) }
                    }
                    if (tool?.toolType == ToolType.EDIT_FILE && tool.output.isNotBlank()) {
                        Text(tool.output.take(4096), fontFamily = ChatMono, style = ChatType.subtitle, maxLines = 12)
                    }
                    command?.takeIf { it.isNotBlank() }?.let {
                        Text(it, fontFamily = ChatMono, style = MaterialTheme.typography.labelSmall, color = colors.onSurface)
                    }
                    prm.str("reason")?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                    prm.o("permissions")?.let {
                        Text(it.toString(), fontFamily = ChatMono, style = MaterialTheme.typography.labelSmall, color = colors.onSurface)
                    }
                    prm.str("cwd")?.let { Text(it, fontFamily = ChatMono, style = ChatType.subtitle) }
                    if (rule.isNotEmpty()) Text(rule.joinToString(" "), fontFamily = ChatMono)
                    if (confirmingRule) ConfirmAction(C.alwaysAllowRule, C.ruleWarning + "\n" + rule.joinToString(" "),
                        { confirmingRule = false }) { controller.approveRule(p.key, snapshot) }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(C.denyHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { controller.approve(p.key, always = false, shown = snapshot) }) { Text(C.allowOnce) }
                        if (p.method != "mcpServer/elicitation/request") {
                            OutlinedButton(onClick = { controller.approve(p.key, always = true, shown = snapshot) }) { Text(C.allowSession) }
                        }
                        if (rule.isNotEmpty()) {
                            OutlinedButton(onClick = { confirmingRule = true }) { Text(C.alwaysAllowRule) }
                        }
                        TextButton(onClick = { controller.deny(p.key, note.ifBlank { null }, snapshot) }) { Text(C.deny) }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueuePanel(snapshot: DesktopCodexSnapshot, controller: DesktopCodexController) {
    val view = snapshot.queueView ?: return
    val colors = MaterialTheme.colorScheme
    if (view.queue.key.chat != snapshot.currentConversation?.id) return
    val unconfirmed = view.queue.paused == QueuePause.UNCONFIRMED
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (unconfirmed) AppColors.dangerContainer else colors.surfaceContainer,
        border = BorderStroke(1.dp, if (unconfirmed) colors.error else colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.heightIn(max = 148.dp).verticalScroll(rememberScrollState()).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!unconfirmed && view.queue.sending == null) {
                val pause = view.queue.paused == null
                TextButton({ controller.pauseQueue(snapshot, pause) }) { Text(if (pause) C.pauseQueue else C.resumeQueue) }
            }
            Text(if (unconfirmed) C.unconfirmedTitle else C.queuedTitle, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
            if (unconfirmed) {
                Text(C.unconfirmedBody, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                Button(onClick = { controller.reconcileUnconfirmed(snapshot) }, enabled = !snapshot.reconciling) {
                    Text(if (snapshot.reconciling) C.reconciling else C.reconcile)
                }
            }
            snapshot.reconcileMessage?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant) }
            view.queue.items.forEach { item ->
                key(item.id) {
                    var discard by remember { mutableStateOf(false) }
                    var interrupt by remember(view.turn) { mutableStateOf(false) }
                    var edit by remember(item.text) { mutableStateOf<String?>(null) }
                    if (discard) ConfirmAction(C.discardQueued, C.discardWarning, { discard = false }) {
                        controller.discardQueued(item.id, snapshot)
                    }
                    if (interrupt) StopGenerationDialog(true, { interrupt = false }) {
                        interrupt = false
                        controller.sendQueued(item.id, snapshot)
                    }
                    Text((listOf(item.text.take(120)) + item.attachments.map { it.name }).joinToString(" "),
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurface, maxLines = 3)
                    if (view.queue.sending == item.id) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    } else if (edit != null) {
                        OutlinedTextField(edit.orEmpty(), { edit = it }, maxLines = 3)
                        Row {
                            Button({
                                controller.editQueued(snapshot, item.id, edit.orEmpty())
                                edit = null
                            }, enabled = !edit.isNullOrBlank() || item.attachments.isNotEmpty()) { Text(C.save) }
                            TextButton({ edit = null }) { Text(L.common.cancel) }
                        }
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!unconfirmed) {
                                OutlinedButton(onClick = {
                                    if (view.turn != null) interrupt = true else controller.sendQueued(item.id, snapshot)
                                }, enabled = view.canSendNow) { Text(C.sendQueued) }
                                TextButton({
                                    if (view.queue.paused == null) controller.pauseQueue(snapshot, true)
                                    edit = item.text
                                }) { Text(C.edit) }
                            }
                            TextButton(onClick = { discard = true }) { Text(C.discardQueued) }
                        }
                    }
                }
            }
        }
    }
}
