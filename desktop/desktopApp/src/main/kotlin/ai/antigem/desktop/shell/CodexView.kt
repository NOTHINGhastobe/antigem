package ai.antigem.desktop.shell

import ai.antigem.data.agent.codex.*
import ai.antigem.data.agent.opencode.a
import ai.antigem.data.agent.opencode.o
import ai.antigem.data.agent.opencode.str
import ai.antigem.data.agent.queue.QueuePause
import ai.antigem.data.remote.dto.AskQuestionResponseItemDto
import ai.antigem.desktop.session.DesktopCodexController
import ai.antigem.desktop.session.DesktopCodexSnapshot
import ai.antigem.domain.model.*
import ai.antigem.i18n.L
import ai.antigem.i18n.L.desktopCodex as C
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

private val codexAccent = Color(0xff186456)
private val codexMuted = Color(0xff52636a)
private val codexCard = Color(0xfff7f9f9)
private val codexWarn = Color(0xff9a5800)

private val THOUGHT_BLOCK = Regex("""<!-- thought(?::streaming)? -->[\s\S]*?<!-- /thought -->""")
private val TOOL_MARKER = Regex("""<!-- tool_call:[^>]+ -->""")
private val ERROR_BLOCK = Regex("""<!-- error -->\s*([\s\S]*?)\s*<!-- /error -->""")

/**
 * Temporary Phase 10 desktop view consuming production [DesktopCodexController] state directly.
 * Retire in Phases 12–15 when shared chat UI lands.
 */
@Composable
internal fun CodexWorkspacePanel(controller: DesktopCodexController) {
    val snapshot by controller.state.collectAsState()
    if (!snapshot.open) return

    Surface(shape = RoundedCornerShape(14.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Codex", style = MaterialTheme.typography.h6, fontWeight = FontWeight.SemiBold)
                    val subtitle = buildList {
                        add(snapshot.codexState.label)
                        snapshot.account?.email?.takeIf { it.isNotBlank() }?.let { add(it) }
                            ?: snapshot.account?.type?.takeIf { it.isNotBlank() }?.let { add(it) }
                    }.joinToString("  ·  ")
                    Text(subtitle, color = codexMuted, style = MaterialTheme.typography.body2)
                }
                OutlinedButton(onClick = controller::retryConnections) { Text(C.refresh) }
                TextButton(onClick = controller::closeCodex) { Text(C.close) }
            }

            if (snapshot.disabled) {
                Text(C.disabled, color = MaterialTheme.colors.error)
                return@Column
            }
            if (snapshot.probing) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                return@Column
            }
            snapshot.storageProblem?.let {
                Text("${C.storageProblem} (${it.name})", color = MaterialTheme.colors.error)
            }
            snapshot.sessionError?.let {
                Text(it, color = MaterialTheme.colors.error)
            }
            if (!snapshot.sessionReady) {
                snapshot.status?.error?.takeIf { it.isNotBlank() }?.let {
                    Text(it, color = MaterialTheme.colors.error)
                }
                if (snapshot.codexState == CodexState.SIGNED_OUT) {
                    Text(C.signedOutHint, color = codexMuted, style = MaterialTheme.typography.body2)
                }
                Button(onClick = controller::retryConnections) { Text(L.desktopAttach.retry) }
                return@Column
            }

            CodexControlsBar(snapshot, controller)
            snapshot.pendingProviderSwitch?.let { sw ->
                Surface(shape = RoundedCornerShape(10.dp), color = codexCard, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(L.codex.providers.switchProviderInThisChat, fontWeight = FontWeight.SemiBold)
                        Text(L.codex.providers.thisChatRunsOnFromMovingIt(sw.fromLabel, sw.toLabel), style = MaterialTheme.typography.body2)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = controller::startNewChatWithPendingModel) { Text(L.codex.providers.startANewChatWithIt) }
                            OutlinedButton(onClick = controller::confirmProviderSwitch) { Text(L.codex.providers.moveThisChat) }
                            TextButton(onClick = controller::cancelProviderSwitch) { Text(L.common.cancel) }
                        }
                    }
                }
            }

            Divider()

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.width(240.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(C.threads, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = controller::newChat) { Text(C.newChat) }
                    }
                    val unsent = snapshot.savedDrafts.filter { it.local != null }
                    if (unsent.isNotEmpty()) {
                        Text(C.drafts, color = codexMuted, style = MaterialTheme.typography.caption)
                        unsent.forEach { draft ->
                            val selected = snapshot.currentConversation?.id == draft.id
                            OutlinedButton(
                                onClick = { controller.selectConversation(draft.id) },
                                modifier = Modifier.fillMaxWidth(),
                                border = if (selected) BorderStroke(1.5.dp, codexAccent) else ButtonDefaults.outlinedBorder,
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(draft.local?.title ?: C.newChat, maxLines = 1)
                                    draft.message?.text?.takeIf { it.isNotBlank() }?.let {
                                        Text(it.take(40), color = codexMuted, style = MaterialTheme.typography.caption, maxLines = 1)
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
                            border = if (selected) BorderStroke(1.5.dp, codexAccent) else ButtonDefaults.outlinedBorder,
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Text((if (conv.isRunning) "● " else "") + conv.title, maxLines = 1)
                                conv.workspaceUri.removePrefix("file://").takeIf { it.isNotBlank() }?.let { path ->
                                    Text(path.substringAfterLast('/'), color = codexMuted, style = MaterialTheme.typography.caption, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val current = snapshot.currentConversation
                    if (current == null) {
                        Text(C.emptyThread, color = codexMuted)
                    } else {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(current.title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            if (snapshot.hasOlderHistory) {
                                OutlinedButton(onClick = controller::loadOlder) { Text(C.loadOlder) }
                            }
                        }
                        if (snapshot.isLoadingConversation) LinearProgressIndicator(Modifier.fillMaxWidth())
                        snapshot.conversationError?.let { Text(it, color = MaterialTheme.colors.error) }
                        snapshot.notice?.let { Text(it, color = codexWarn, style = MaterialTheme.typography.body2) }

                        SelectionContainer {
                            Column(
                                Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 460.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                snapshot.messages.forEach { msg ->
                                    MessageCard(msg, !snapshot.isStreaming, controller)
                                }
                            }
                        }

                        if (snapshot.pendingApprovals.isNotEmpty()) {
                            ApprovalsPanel(snapshot.pendingApprovals, snapshot.messages, controller)
                        }

                        QueuePanel(snapshot, controller)
                        ComposerPanel(snapshot, controller)
                    }
                    snapshot.lastToast?.let { Text(it, color = codexMuted, style = MaterialTheme.typography.caption) }
                }
            }
        }
    }
}

@Composable
private fun CodexControlsBar(snapshot: DesktopCodexSnapshot, controller: DesktopCodexController) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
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
            Text(C.planMode, style = MaterialTheme.typography.body2)
        }
        if (snapshot.planMode && snapshot.lastPlan != null && !snapshot.isStreaming) {
            OutlinedButton(onClick = controller::implementPlan) { Text(C.implementPlan) }
        }
    }
    snapshot.modelsError?.let { Text(it, color = MaterialTheme.colors.error, style = MaterialTheme.typography.caption) }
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
                DropdownMenuItem(onClick = { expanded = false; action() }) {
                    Text(text)
                }
            }
        }
    }
}

@Composable
private fun MessageCard(msg: ChatMessage, canRetry: Boolean, controller: DesktopCodexController) {
    val bg = if (msg.role == MessageRole.USER) Color(0xffeaf3f1) else codexCard
    Surface(shape = RoundedCornerShape(10.dp), color = bg, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val roleLabel = when (msg.role) {
                    MessageRole.USER -> "You"
                    MessageRole.ASSISTANT -> "Codex" + (msg.modelId?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: "")
                    MessageRole.TOOL -> "Tool"
                    MessageRole.SUMMARY -> "Summary"
                    MessageRole.SYSTEM -> "System"
                }
                Text(roleLabel, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.caption, color = codexAccent, modifier = Modifier.weight(1f))
                if (msg.isStreaming) Text("streaming…", style = MaterialTheme.typography.caption, color = codexWarn)
                if (msg.role == MessageRole.ASSISTANT && !msg.isStreaming && canRetry) {
                    TextButton(onClick = { controller.regenerate(msg.id) }) { Text(C.retryReply) }
                }
            }
            msg.thoughtText?.takeIf { it.isNotBlank() }?.let { thought ->
                Text("Thinking: $thought", color = codexMuted, style = MaterialTheme.typography.caption)
            }
            val cleaned = msg.content
                .replace(THOUGHT_BLOCK, "")
                .replace(TOOL_MARKER, "")
                .replace(ERROR_BLOCK) { match -> "Error: " + match.groupValues[1] }
                .trim()
            if (cleaned.isNotBlank()) Text(cleaned, style = MaterialTheme.typography.body2)

            msg.toolCalls.forEach { tc ->
                if (tc.toolType == ToolType.ASK_CHOICE && tc.status == "AWAITING_CHOICE" && tc.questionnaire != null) {
                    QuestionCard(tc, tc.questionnaire!!, controller)
                } else {
                    Surface(shape = RoundedCornerShape(8.dp), color = Color.White, border = BorderStroke(1.dp, Color(0xffdce3e4)), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${tc.name} [${tc.status}]  ${tc.command}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.caption)
                            if (tc.output.isNotBlank()) {
                                Text(tc.output.take(600), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.caption, color = codexMuted)
                            }
                            if (tc.detailPending) {
                                OutlinedButton(onClick = { controller.requestToolDetail(tc) }) { Text(C.loadFullOutput) }
                            }
                        }
                    }
                }
            }
            msg.tokenUsage?.takeIf { it.totalTokens > 0 }?.let { u ->
                Text("Tokens: ${u.totalTokens} (in ${u.promptTokens} / out ${u.outputTokens})", color = codexMuted, style = MaterialTheme.typography.caption)
            }
        }
    }
}

@Composable
private fun QuestionCard(toolCall: ToolCall, q: ChoiceQuestionnaire, controller: DesktopCodexController) {
    val selected = remember(toolCall.id) { mutableStateMapOf<String, Set<String>>() }
    val custom = remember(toolCall.id) { mutableStateMapOf<String, String>() }
    Surface(shape = RoundedCornerShape(8.dp), color = Color(0xfffff8eb), border = BorderStroke(1.dp, codexWarn), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(q.title, fontWeight = FontWeight.SemiBold)
            q.questions.forEach { item ->
                Text(item.prompt, style = MaterialTheme.typography.body2, fontWeight = FontWeight.Medium)
                val chosen = selected[item.id].orEmpty()
                item.options.forEach { opt ->
                    val on = opt.id in chosen
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(on, { checked ->
                            selected[item.id] = if (item.isMultiSelect) {
                                if (checked) chosen + opt.id else chosen - opt.id
                            } else {
                                if (checked) setOf(opt.id) else emptySet()
                            }
                        })
                        Text(opt.label + (opt.description?.let { " — $it" } ?: ""), style = MaterialTheme.typography.body2)
                    }
                }
                if (item.allowCustomAnswer) {
                    OutlinedTextField(
                        value = custom[item.id].orEmpty(),
                        onValueChange = { custom[item.id] = it },
                        label = { Text(C.customAnswer) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val responses = q.questions.map { item ->
                        AskQuestionResponseItemDto(
                            question = item.prompt,
                            selectedOptionIds = selected[item.id].orEmpty().toList(),
                            writeInResponse = custom[item.id]?.trim()?.takeIf { it.isNotBlank() },
                            isMultiSelect = if (item.isMultiSelect) true else null,
                        )
                    }
                    controller.submitChoices(toolCall, responses)
                }) { Text(C.submitAnswers) }
                TextButton(onClick = { controller.cancelChoices(toolCall) }) { Text(C.cancelQuestion) }
            }
        }
    }
}

@Composable
private fun ApprovalsPanel(pending: List<CodexPending>, messages: List<ChatMessage>, controller: DesktopCodexController) {
    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xfffff8eb), border = BorderStroke(1.dp, codexWarn), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(C.pendingApprovals, fontWeight = FontWeight.SemiBold, color = codexWarn)
            pending.forEach { p ->
                var note by remember(p.key) { mutableStateOf("") }
                val prm = p.params
                val tool = p.itemId?.let { CodexTranscript.safeId(it) }?.let { id ->
                    messages.asReversed().firstNotNullOfOrNull { m -> m.toolCalls.firstOrNull { it.id == id } }
                }
                val command = prm.str("command")?.let { CodexTranscript.unwrapShell(it) }
                    ?: prm.a("command")?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }?.joinToString(" ")
                    ?: tool?.command
                val rule = prm.a("proposedExecpolicyAmendment")?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(p.method, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.body2)
                    command?.takeIf { it.isNotBlank() }?.let {
                        Text(it, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.caption)
                    }
                    prm.str("reason")?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.caption, color = codexMuted) }
                    prm.o("permissions")?.let { Text(it.toString(), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.caption) }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(C.denyHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { controller.approve(p.key, always = false) }) { Text(C.allowOnce) }
                        OutlinedButton(onClick = { controller.approve(p.key, always = true) }) { Text(C.allowSession) }
                        if (rule.isNotEmpty()) {
                            OutlinedButton(onClick = { controller.approveRule(p.key) }) { Text(C.alwaysAllowRule) }
                        }
                        TextButton(onClick = { controller.deny(p.key, note.ifBlank { null }) }) { Text(C.deny) }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueuePanel(snapshot: DesktopCodexSnapshot, controller: DesktopCodexController) {
    val view = snapshot.queueView ?: return
    val unconfirmed = view.queue.paused == QueuePause.UNCONFIRMED
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (unconfirmed) Color(0xfffff2f0) else codexCard,
        border = BorderStroke(1.dp, if (unconfirmed) MaterialTheme.colors.error else Color(0xffdce3e4)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (unconfirmed) C.unconfirmedTitle else C.queuedTitle, fontWeight = FontWeight.SemiBold)
            if (unconfirmed) {
                Text(C.unconfirmedBody, style = MaterialTheme.typography.caption)
                Button(onClick = controller::reconcileUnconfirmed, enabled = !snapshot.reconciling) {
                    Text(if (snapshot.reconciling) C.reconciling else C.reconcile)
                }
            }
            snapshot.reconcileMessage?.let { Text(it, style = MaterialTheme.typography.caption, color = codexMuted) }
            view.queue.items.forEach { item ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.text.take(120), Modifier.weight(1f), style = MaterialTheme.typography.body2)
                    if (!unconfirmed) {
                        OutlinedButton(onClick = { controller.sendQueued(item.id) }, enabled = view.canSendNow) { Text(C.sendQueued) }
                    }
                    TextButton(onClick = { controller.discardQueued(item.id) }) { Text(C.discardQueued) }
                }
            }
        }
    }
}

@Composable
private fun ComposerPanel(snapshot: DesktopCodexSnapshot, controller: DesktopCodexController) {
    val editor = snapshot.editor ?: return
    val savedText = editor.message?.text.orEmpty()
    val savedRange = TextRange(editor.anchor.coerceIn(0, savedText.length), editor.cursor.coerceIn(0, savedText.length))
    var field by remember(editor.id) { mutableStateOf(TextFieldValue(savedText, savedRange)) }
    LaunchedEffect(editor.id, savedText) {
        if (field.text != savedText) field = TextFieldValue(savedText, savedRange)
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = field,
            onValueChange = { next ->
                field = next
                controller.editDraft(next.text, next.selection.start, next.selection.end)
            },
            label = { Text(C.messageHint) },
            modifier = Modifier.weight(1f),
        )
        if (snapshot.isStreaming) {
            Button(onClick = controller::stop) { Text(C.stop) }
        } else {
            Button(
                onClick = controller::sendDraft,
                enabled = savedText.isNotBlank() && !snapshot.codexState.isBlocking,
            ) { Text(C.send) }
        }
    }
}
