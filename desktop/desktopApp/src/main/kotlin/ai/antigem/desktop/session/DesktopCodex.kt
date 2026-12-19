package ai.antigem.desktop.session

import ai.antigem.data.agent.AttachedFileBlocks
import ai.antigem.data.agent.ChatSessionStore
import ai.antigem.data.agent.codex.*
import ai.antigem.data.agent.opencode.bool
import ai.antigem.data.agent.opencode.o
import ai.antigem.data.agent.opencode.obj
import ai.antigem.data.agent.opencode.str
import ai.antigem.data.agent.queue.QueuePause
import ai.antigem.data.agent.queue.QueueView
import ai.antigem.data.media.DesktopInlineMediaCache
import ai.antigem.data.remote.dto.AskQuestionResponseItemDto
import ai.antigem.desktop.profile.*
import ai.antigem.desktop.render.DesktopMediaContext
import ai.antigem.desktop.transport.*
import ai.antigem.domain.model.*
import ai.antigem.ui.chat.ScreenFeed
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.Path
import java.util.Base64
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Central desktop Codex registration toggle (Phase 10 recovery disables only this). */
internal object DesktopCodexRegistration {
    @Volatile var enabled: Boolean = true
}

/** Owner-scoped Codex preferences persisted through Phase 06 atomic PreferenceFile. */
internal class DesktopCodexPreferences(
    private val file: PreferenceFile<CodexSessionPrefs>,
    scope: CoroutineScope,
    initialRevision: String?,
    initial: CodexSessionPrefs,
) : CodexSettings {
    private val _model = MutableStateFlow(initial.model)
    override val model: StateFlow<String> = _model.asStateFlow()

    private val _effort = MutableStateFlow(initial.effort)
    override val effort: StateFlow<String> = _effort.asStateFlow()

    private val _permissionMode = MutableStateFlow(initial.permissionMode)
    override val permissionMode: StateFlow<String> = _permissionMode.asStateFlow()

    @Volatile private var picker: String = initial.pickerProvider
    private val _problem = MutableStateFlow<Access.Problem?>(null)
    val problem: StateFlow<Access.Problem?> = _problem.asStateFlow()

    private var revision: String? = initialRevision
    private val writes = Channel<Unit>(Channel.CONFLATED)
    private var pendingFlush: CompletableDeferred<Boolean>? = null

    init {
        scope.launch {
            for (signal in writes) {
                val flush = pendingFlush
                pendingFlush = null
                if (_problem.value != null) {
                    flush?.complete(false)
                    continue
                }
                val snapshot = CodexSessionPrefs(
                    model = _model.value,
                    effort = _effort.value,
                    permissionMode = _permissionMode.value,
                    pickerProvider = picker,
                )
                when (val saved = file.save(revision, snapshot)) {
                    is Access.Ready -> {
                        revision = saved.value.revision
                        flush?.complete(true)
                    }
                    is Access.Problem -> {
                        _problem.value = saved
                        flush?.complete(false)
                    }
                }
            }
        }
    }

    override fun setModel(id: String) {
        if (_model.value == id) return
        _model.value = id
        writes.trySend(Unit)
    }

    override fun setEffort(effort: String) {
        if (_effort.value == effort) return
        _effort.value = effort
        writes.trySend(Unit)
    }

    override fun setPermissionMode(mode: String) {
        if (mode !in CodexPolicy.MODES || _permissionMode.value == mode) return
        _permissionMode.value = mode
        writes.trySend(Unit)
    }

    override fun pickerProvider(): String = picker

    override fun setPickerProvider(id: String) {
        if (picker == id) return
        picker = id
        writes.trySend(Unit)
    }

    suspend fun flush(): Boolean {
        val signal = pendingFlush ?: CompletableDeferred<Boolean>().also { pendingFlush = it }
        writes.trySend(Unit)
        return signal.await()
    }
}

internal class DesktopCodexBackendHost(
    private val cache: DesktopInlineMediaCache,
    private val mediaDir: Path,
    private val baseBridgeUrl: String,
    private val workspacePath: () -> String?,
) : CodexBackendHost {
    override fun storeDataUri(dataUri: String): String = cache.storedDataUri(dataUri)

    override fun rawFileUrl(path: String): String =
        if (path.isBlank()) "" else "$baseBridgeUrl/api/fs/raw?path=${URLEncoder.encode(path, "UTF-8")}"

    override fun mimeOf(path: String): String = AttachedFileBlocks.fallbackMimeOf(path)

    override fun defaultWorkspacePath(): String? = workspacePath()

    override fun base64Of(attachment: ChatAttachment): String? {
        attachment.base64?.takeIf { it.isNotBlank() }?.let { return it }
        val uri = attachment.localUri?.takeIf { it.startsWith("file:") } ?: return null
        return runCatching {
            val file = Path.of(URI(uri)).normalize()
            val expectedDir = mediaDir.normalize()
            if (file.parent != expectedDir || !Files.isRegularFile(file, NOFOLLOW_LINKS)) return null
            Base64.getEncoder().encodeToString(Files.readAllBytes(file))
        }.getOrNull()
    }
}

internal fun resolveCodexAccount(
    state: CodexState,
    account: CodexAccount?,
    providers: List<CodexProvider>,
): Account? {
    val hasCustomModels = providers.any { it.models.isNotEmpty() }
    if (state.withCustomModels(hasCustomModels) != CodexState.READY) return null
    return when {
        account != null && !account.email.isNullOrBlank() ->
            Account.Provider("codex-${account.type.ifBlank { "account" }}", AccountId(account.email.trim().lowercase()))
        account != null && account.isApiKey ->
            Account.Provider("codex-api-key", AccountId("default"))
        account != null ->
            Account.Provider(
                "codex-${account.type.ifBlank { "account" }}",
                AccountId(account.plan?.takeIf { it.isNotBlank() } ?: "authenticated"),
            )
        state == CodexState.SIGNED_OUT && hasCustomModels ->
            Account.Provider("codex-custom-providers", AccountId("configured"))
        else ->
            Account.Provider("codex-custom", AccountId("bridge-configured"))
    }
}

private class CodexOwnerService(
    private val delegate: BridgeGeneration,
    override val owner: SessionOwner,
) : OwnerService {
    override val endpoint = delegate.endpoint
    override val generation = delegate.generation
    override val hubState = delegate.hubState
    override suspend fun projects() = delegate.projects()
    override suspend fun signedIn() = delegate.signedIn()
    override suspend fun cancelInvocation(cascadeId: String) = delegate.cancelInvocation(cascadeId)
    override fun openCodeEvents() = delegate.openCodeEvents()
    fun codexTransport(): CodexBridgeTransport = delegate.codexTransport()
}

internal data class DesktopCodexSnapshot(
    val open: Boolean = false,
    val disabled: Boolean = false,
    val probing: Boolean = false,
    val codexState: CodexState = CodexState.CHECKING,
    val status: CodexStatus? = null,
    val account: CodexAccount? = null,
    val storageProblem: Access.Problem? = null,
    val sessionError: String? = null,
    val sessionReady: Boolean = false,
    val projects: List<Project> = emptyList(),
    val selectedWorkspace: Project? = null,
    val availableModels: List<AiModel> = emptyList(),
    val modelsError: String? = null,
    val selectedModelId: String = "",
    val efforts: List<String> = emptyList(),
    val effort: String = "",
    val permissionMode: String = CodexPolicy.MODE_AUTO,
    val planMode: Boolean = false,
    val lastPlan: String? = null,
    val pendingProviderSwitch: CodexProviderSwitch? = null,
    val conversations: List<Conversation> = emptyList(),
    val savedDrafts: List<Editor> = emptyList(),
    val currentConversation: Conversation? = null,
    val feedOwner: Any = Any(),
    val feed: ScreenFeed = ScreenFeed(null, emptyList(), false),
    val isStreaming: Boolean = false,
    val conversationError: String? = null,
    val notice: String? = null,
    val pendingApprovals: List<CodexPending> = emptyList(),
    val editor: Editor? = null,
    val queueView: QueueView? = null,
    val hasOlderHistory: Boolean = false,
    val reconciling: Boolean = false,
    val reconcileMessage: String? = null,
    val lastToast: String? = null,
    val mediaContext: DesktopMediaContext = DesktopMediaContext(),
) {
    val messages get() = feed.messages
    val isLoadingConversation get() = feed.loadingFor(currentConversation?.id)
}

/**
 * Owns one desktop Codex chat session bound to an attached local [BridgeGeneration].
 * All mutations serialize on the window dispatcher; detaching or switching endpoints cancels everything.
 */
internal class DesktopCodexController(
    private val scope: CoroutineScope,
    private val roots: DesktopRoots,
    private val preferences: Preferences,
    private val uiDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val workerDispatcher: CoroutineDispatcher = Dispatchers.Default.limitedParallelism(1),
) : AutoCloseable {
    private val mutable = MutableStateFlow(DesktopCodexSnapshot())
    val state: StateFlow<DesktopCodexSnapshot> = mutable.asStateFlow()

    private var runJob: Job? = null
    private var commands: Channel<suspend () -> Unit>? = null
    private var activeSession: DesktopChatSession? = null
    private var activeBackend: CodexChatBackend? = null
    private var activePrefs: DesktopCodexPreferences? = null
    private var activeGeneration: BridgeGeneration? = null
    private var activeTransport: StateFlow<Connection>? = null
    private var activeWorkspace: Project? = null
    private var activeMediaContext: DesktopMediaContext = DesktopMediaContext()
    private var closed = false

    fun open(generation: BridgeGeneration, transport: StateFlow<Connection>, workspace: Project? = null) {
        if (closed) return
        stopCurrent()
        if (!DesktopCodexRegistration.enabled) {
            mutable.value = DesktopCodexSnapshot(open = true, disabled = true)
            return
        }
        activeGeneration = generation
        activeTransport = transport
        activeWorkspace = workspace
        mutable.value = DesktopCodexSnapshot(
            open = true,
            probing = true,
            codexState = CodexState.CHECKING,
            selectedWorkspace = workspace,
        )
        runJob = scope.launch(uiDispatcher) {
            runSession(generation, transport, workspace)
        }
    }

    fun closeCodex() {
        stopCurrent()
        mutable.value = DesktopCodexSnapshot()
    }

    override fun close() {
        closed = true
        closeCodex()
    }

    private fun stopCurrent() {
        runJob?.cancel()
        runJob = null
        commands?.close()
        commands = null
        activeBackend?.stop()
        activeBackend = null
        activeSession = null
        activePrefs = null
        activeGeneration = null
        activeTransport = null
        activeWorkspace = null
        activeMediaContext = DesktopMediaContext()
    }

    private suspend fun runSession(
        generation: BridgeGeneration,
        transport: StateFlow<Connection>,
        workspace: Project?,
    ) {
        while (currentCoroutineContext().isActive) {
            val currentAttached = transport.value as? Connection.Attached
            if (currentAttached == null || currentAttached.service !== generation) {
                mutable.value = DesktopCodexSnapshot(open = true, codexState = CodexState.OFFLINE)
                return
            }
            val probeClient = CodexBridgeClient(generation.codexTransport(), ioDispatcher)
            val statusResult = probeClient.status()
            val st = statusResult.getOrElse { e ->
                val codexState = when {
                    e is CodexUnavailableException && e.disabled -> CodexState.DISABLED
                    e is CodexUnavailableException && e.outdated -> CodexState.OUTDATED
                    e is IOException -> CodexState.OFFLINE
                    else -> CodexState.ERROR
                }
                mutable.value = DesktopCodexSnapshot(
                    open = true,
                    codexState = codexState,
                    status = CodexStatus(error = e.message),
                    selectedWorkspace = workspace,
                )
                return
            }
            if (!st.installed) {
                mutable.value = DesktopCodexSnapshot(
                    open = true,
                    codexState = CodexState.NOT_INSTALLED,
                    status = st,
                    selectedWorkspace = workspace,
                )
                return
            }
            val accountRes = probeClient.rpc("account/read", buildJsonObject { put("refreshToken", false) })
            val accountObj = accountRes.getOrElse { e ->
                mutable.value = DesktopCodexSnapshot(
                    open = true,
                    codexState = CodexState.ERROR,
                    status = st.copy(error = e.message),
                    selectedWorkspace = workspace,
                )
                return
            }.obj()
            val accJson = accountObj.o("account")
            val probedAccount = accJson?.let { CodexAccount(it.str("type").orEmpty(), it.str("email"), it.str("planType")) }
            val needsAuth = accountObj?.bool("requiresOpenaiAuth") == true
            val probedState = if (probedAccount == null && needsAuth) CodexState.SIGNED_OUT else CodexState.READY
            val probedProviders = probeClient.providers().getOrNull()?.takeIf { it.success }?.providers.orEmpty()
            val projects = runCatching { generation.projects() }.getOrDefault(emptyList())
            val resolvedAccount = resolveCodexAccount(probedState, probedAccount, probedProviders)
            if (resolvedAccount == null) {
                mutable.value = DesktopCodexSnapshot(
                    open = true,
                    codexState = CodexState.SIGNED_OUT,
                    status = st,
                    account = probedAccount,
                    projects = projects,
                    selectedWorkspace = workspace,
                )
                return
            }

            val workspaceScope = workspace?.path?.takeIf { it.isNotBlank() }?.let { Workspace.Project(WorkspaceId(it)) }
                ?: Workspace.Projectless
            val owner = SessionOwner(
                host = generation.owner.host,
                workspace = workspaceScope,
                account = resolvedAccount,
                kind = AgentKind.CODEX,
                agent = AgentId("codex"),
            )
            val prefFile = preferences.codex(owner)
            val initialPrefs: Pair<String?, CodexSessionPrefs> = when (val loaded = prefFile.read()) {
                Access.Problem.MISSING -> null to CodexSessionPrefs()
                is Access.Ready -> loaded.value.revision to loaded.value.preferences
                is Access.Problem -> {
                    mutable.value = DesktopCodexSnapshot(
                        open = true,
                        codexState = probedState,
                        status = st,
                        account = probedAccount,
                        storageProblem = loaded,
                        projects = projects,
                        selectedWorkspace = workspace,
                    )
                    return
                }
            }

            val derivedConnection = MutableStateFlow<Connection>(Connection.Attached(CodexOwnerService(generation, owner)))
            var reopen = false
            coroutineScope {
                val watchTransport = launch(start = CoroutineStart.UNDISPATCHED) {
                    transport.first { (it as? Connection.Attached)?.service !== generation }
                    derivedConnection.value = Connection.Disconnected
                }
                try {
                    withDesktopChat(
                        roots = roots,
                        owner = owner,
                        connection = derivedConnection,
                        factory = DesktopAgentFactory { service, store, sessionScope ->
                            val codexService = service as CodexOwnerService
                            val codexPrefs = DesktopCodexPreferences(prefFile, sessionScope, initialPrefs.first, initialPrefs.second)
                            activePrefs = codexPrefs
                            val cacheRoot = roots.session(owner).cache
                            val mediaCache = DesktopInlineMediaCache(cacheRoot) { sessionScope.ensureActive() }
                            val codexTransport = codexService.codexTransport()
                            val bridgeBase = codexTransport.baseHttpUrl().trimEnd('/')
                            activeMediaContext = DesktopMediaContext(
                                inlineMediaCache = mediaCache,
                                bridgeBaseUrl = bridgeBase,
                                bridgeHttpClient = codexTransport.httpClient,
                                workspaceUri = workspace?.path,
                            )
                            val host = DesktopCodexBackendHost(
                                cache = mediaCache,
                                mediaDir = cacheRoot.resolve("inline-media"),
                                baseBridgeUrl = bridgeBase,
                                workspacePath = { workspace?.path },
                            )
                            val client = CodexBridgeClient(codexTransport, ioDispatcher)
                            CodexChatBackend(
                                backendScope = sessionScope,
                                store = store,
                                prefs = codexPrefs,
                                client = client,
                                host = host,
                                rememberChoices = true,
                                skipQuestions = false,
                                toolPreviews = true,
                                mainDispatcher = uiDispatcher,
                                worker = workerDispatcher,
                            ).also {
                                activeBackend = it
                                it.start()
                            }
                        },
                        dispatcher = uiDispatcher,
                    ) {
                        val session = this
                        val backend = requireNotNull(activeBackend)
                        val codexPrefs = requireNotNull(activePrefs)
                        activeSession = session
                        val cmdChannel = Channel<suspend () -> Unit>(Channel.UNLIMITED)
                        commands = cmdChannel

                        mutable.value = DesktopCodexSnapshot(
                            open = true,
                            codexState = probedState,
                            status = st,
                            account = probedAccount,
                            sessionReady = true,
                            projects = projects,
                            selectedWorkspace = workspace,
                            permissionMode = codexPrefs.permissionMode.value,
                            selectedModelId = codexPrefs.model.value,
                            effort = codexPrefs.effort.value,
                            savedDrafts = session.savedDrafts(),
                            editor = session.editor.value,
                            queueView = session.queue.view.value,
                            mediaContext = activeMediaContext,
                        )

                        fun publish() {
                            val cur = backend.currentConversation.value
                            val messages = backend.messages.value
                            val loading = backend.isLoadingConversation.value
                            val previous = mutable.value.feed
                            val feed = if (previous.chatId == cur?.id && previous.messages === messages && previous.loading == loading)
                                previous else ScreenFeed(cur?.id, messages, loading)
                            val effectiveWorkspace = cur?.workspaceUri?.takeIf { it.isNotBlank() } ?: workspace?.path
                            val effectiveMedia = if (activeMediaContext.workspaceUri == effectiveWorkspace) {
                                activeMediaContext
                            } else {
                                activeMediaContext.copy(workspaceUri = effectiveWorkspace)
                            }
                            mutable.value = mutable.value.copy(
                                probing = false,
                                codexState = backend.chatState.value.let { if (it == CodexState.CHECKING) probedState else it },
                                status = backend.status.value ?: st,
                                account = backend.account.value ?: probedAccount,
                                storageProblem = codexPrefs.problem.value ?: if (session.storageError.value) Access.Problem.STORAGE_ERROR else null,
                                availableModels = backend.availableModels.value,
                                modelsError = backend.modelsError.value,
                                selectedModelId = backend.selectedModelId.value,
                                efforts = backend.efforts.value,
                                effort = backend.effort.value,
                                permissionMode = backend.permissionMode.value,
                                planMode = backend.planMode.value,
                                lastPlan = backend.lastPlan.value,
                                pendingProviderSwitch = backend.pendingProviderSwitch.value,
                                conversations = backend.conversations.value,
                                savedDrafts = session.savedDrafts(),
                                currentConversation = cur,
                                feed = feed,
                                isStreaming = backend.isStreaming.value,
                                conversationError = backend.conversationError.value,
                                notice = backend.notice.value,
                                pendingApprovals = backend.pendingApprovals.value.filter { cur != null && it.threadId == cur.id },
                                editor = session.editor.value,
                                queueView = session.queue.view.value,
                                hasOlderHistory = cur != null && backend.hasOlderHistory(cur.id),
                                mediaContext = effectiveMedia,
                            )
                        }

                        val commandLoop = launch(uiDispatcher) {
                            for (cmd in cmdChannel) {
                                cmd()
                                publish()
                            }
                        }

                        val collector = launch(uiDispatcher) {
                            merge(
                                backend.state,
                                backend.chatState,
                                backend.status,
                                backend.account,
                                backend.providers,
                                backend.providersLoaded,
                                backend.availableModels,
                                backend.modelsError,
                                backend.selectedModelId,
                                backend.efforts,
                                backend.effort,
                                backend.permissionMode,
                                backend.planMode,
                                backend.lastPlan,
                                backend.pendingProviderSwitch,
                                backend.conversations,
                                backend.currentConversation,
                                backend.messages,
                                backend.isStreaming,
                                backend.isLoadingConversation,
                                backend.conversationError,
                                backend.notice,
                                backend.pendingApprovals,
                                session.editor,
                                session.queue.view,
                                session.storageError,
                                codexPrefs.problem,
                            ).collect {
                                publish()
                                val rawState = backend.state.value
                                if (backend.providersLoaded.value && rawState != CodexState.CHECKING &&
                                    rawState != CodexState.OFFLINE && rawState != CodexState.ERROR
                                ) {
                                    val latest = resolveCodexAccount(rawState, backend.account.value, backend.providers.value)
                                    if (latest == null || latest != owner.account) {
                                        reopen = true
                                        derivedConnection.value = Connection.Disconnected
                                    }
                                }
                            }
                        }

                        val toastCollector = launch(uiDispatcher) {
                            backend.toasts.collect { msg ->
                                mutable.value = mutable.value.copy(lastToast = msg)
                            }
                        }

                        try {
                            awaitCancellation()
                        } finally {
                            cmdChannel.close()
                            commandLoop.cancel()
                            collector.cancel()
                            toastCollector.cancel()
                            backend.stop()
                        }
                    }
                } catch (e: CancellationException) {
                    if (reopen && currentCoroutineContext().isActive &&
                        (transport.value as? Connection.Attached)?.service === generation
                    ) {
                        // Loop cleanly into a fresh probe under the updated account/state.
                    } else if (currentCoroutineContext().isActive &&
                        (transport.value as? Connection.Attached)?.service !== generation
                    ) {
                        // Detach also retires the viewport owner and all transcript references.
                        mutable.value = DesktopCodexSnapshot(open = true, codexState = CodexState.OFFLINE)
                    } else {
                        throw e
                    }
                } catch (e: IOException) {
                    mutable.value = DesktopCodexSnapshot(
                        open = true,
                        codexState = probedState,
                        status = st,
                        account = probedAccount,
                        sessionError = e.message ?: "Could not open Codex session",
                        projects = projects,
                        selectedWorkspace = workspace,
                    )
                } finally {
                    watchTransport.cancel()
                    activeBackend?.stop()
                    activeSession = null
                    activeBackend = null
                    activePrefs = null
                    commands = null
                }
            }
            if (!reopen) return
        }
    }

    private fun enqueue(action: suspend (DesktopChatSession, CodexChatBackend) -> Unit) {
        val ch = commands ?: return
        ch.trySend {
            val session = activeSession ?: return@trySend
            val backend = activeBackend ?: return@trySend
            action(session, backend)
        }
    }

    fun newChat() = enqueue { session, backend ->
        val id = "codex-new-" + UUID.randomUUID()
        val ws = activeWorkspace?.path?.takeIf { it.isNotBlank() }?.let {
            if (it.startsWith("file://")) it else "file://$it"
        }.orEmpty()
        val draft = Conversation(
            id = id,
            title = "New Chat",
            modelId = backend.selectedModelId.value,
            sessionId = id,
            workspaceUri = ws,
            agent = AgentKind.CODEX,
        )
        session.select(id, draft)
    }

    fun selectConversation(id: String) = enqueue { session, _ ->
        session.select(id)
    }

    fun selectWorkspace(project: Project?) {
        val gen = activeGeneration ?: return
        val transport = activeTransport ?: return
        if (activeWorkspace?.path == project?.path && mutable.value.sessionReady) return
        open(gen, transport, project)
    }

    fun editDraft(text: String, anchor: Int = text.length, cursor: Int = anchor) = enqueue { session, _ ->
        val entry = session.editor.value ?: return@enqueue
        val files = entry.message?.attachments.orEmpty()
        session.edit(entry.id, text, files, anchor.coerceIn(0, text.length), cursor.coerceIn(0, text.length))
    }

    fun sendDraft() = enqueue { session, _ ->
        val entry = session.editor.value ?: return@enqueue
        session.submit(entry)
    }

    fun stop() = enqueue { session, _ ->
        val turn = session.queue.view.value?.turn
        if (turn != null) session.stop(turn) else session.stopActive()
    }

    fun regenerate(assistantMessageId: String) = enqueue { _, backend ->
        backend.regenerate(assistantMessageId)
    }

    /** A queued viewport callback must still belong to the same live session and selected thread. */
    private fun feedCommand(owner: Any, id: String?, action: (CodexChatBackend) -> Unit) = enqueue { _, backend ->
        if (id != null && mutable.value.feedOwner === owner && backend.currentConversation.value?.id == id &&
            !backend.isLoadingConversation.value) action(backend)
    }

    fun loadOlder(owner: Any = state.value.feedOwner, id: String? = state.value.feed.chatId) =
        feedCommand(owner, id) { it.loadOlder() }

    fun trimFeed(owner: Any, id: String) = feedCommand(owner, id) {
        if (!it.isStreaming.value && it.pendingApprovals.value.isEmpty()) it.trimToNewest()
    }

    fun requestToolDetail(toolCall: ToolCall, owner: Any = state.value.feedOwner, id: String? = state.value.feed.chatId) =
        feedCommand(owner, id) { it.requestToolDetail(toolCall) }

    fun retryConnections() {
        val backend = activeBackend
        if (backend != null) {
            backend.retryConnections()
            return
        }
        val gen = activeGeneration ?: return
        val transport = activeTransport ?: return
        open(gen, transport, activeWorkspace)
    }

    fun selectModel(modelId: String) = enqueue { _, backend -> backend.selectModel(modelId) }
    fun confirmProviderSwitch() = enqueue { _, backend -> backend.confirmProviderSwitch() }
    fun cancelProviderSwitch() = enqueue { _, backend -> backend.cancelProviderSwitch() }
    fun startNewChatWithPendingModel() = enqueue { session, backend ->
        val sw = backend.pendingProviderSwitch.value ?: return@enqueue
        backend.cancelProviderSwitch()
        val id = "codex-new-" + UUID.randomUUID()
        val ws = backend.currentConversation.value?.workspaceUri.orEmpty()
        val draft = Conversation(
            id = id,
            title = "New Chat",
            modelId = sw.modelId,
            sessionId = id,
            workspaceUri = ws,
            agent = AgentKind.CODEX,
        )
        session.select(id, draft)
        backend.selectModel(sw.modelId)
    }

    fun selectEffort(effort: String) = enqueue { _, backend -> backend.selectEffort(effort) }
    fun setPermissionMode(mode: String) = enqueue { _, backend -> backend.setPermissionMode(mode) }
    fun setPlanMode(on: Boolean) = enqueue { _, backend -> backend.setPlanMode(on) }
    fun implementPlan() = enqueue { _, backend -> backend.implementPlan() }

    fun approve(key: String, always: Boolean = false) = enqueue { _, backend -> backend.approve(key, always) }
    fun approveRule(key: String) = enqueue { _, backend -> backend.approveRule(key) }
    fun deny(key: String, feedback: String? = null) = enqueue { _, backend -> backend.deny(key, feedback) }
    fun submitChoices(toolCall: ToolCall, responses: List<AskQuestionResponseItemDto>) =
        enqueue { _, backend -> backend.submitChoices(toolCall, responses) }
    fun cancelChoices(toolCall: ToolCall) = enqueue { _, backend -> backend.cancelChoices(toolCall) }

    /**
     * Reconciles unconfirmed sends against remote history before allowing any resend.
     * Confirmed items are retired; unconfirmed items remain user-paused for explicit action.
     */
    fun reconcileUnconfirmed() = enqueue { session, backend ->
        val view = session.queue.view.value ?: return@enqueue
        if (view.queue.paused != QueuePause.UNCONFIRMED) return@enqueue
        val key = view.queue.key
        val reviewed = view.queue.items
        val threadId = key.chat
        mutable.value = mutable.value.copy(reconciling = true, reconcileMessage = null)
        try {
            if (threadId.startsWith("codex-new-")) {
                backend.refreshThreads()
                session.queue.reconciled(key, reviewed, emptySet())
                session.flush()
                mutable.value = mutable.value.copy(
                    reconciling = false,
                    reconcileMessage = "Thread list refreshed. Review threads before resending.",
                )
                return@enqueue
            }
            val candidates = reviewed.associate { "agm_${it.id}" to it.id }
            val result = backend.reconcileHistory(threadId, candidates.keys)
            result.onSuccess { matchedClientIds ->
                val delivered = matchedClientIds.mapNotNullTo(HashSet()) { candidates[it] }
                session.queue.reconciled(key, reviewed, delivered)
                session.flush()
                val remaining = reviewed.size - delivered.size
                mutable.value = mutable.value.copy(
                    reconciling = false,
                    reconcileMessage = when {
                        delivered.isNotEmpty() && remaining == 0 -> "Confirmed in remote history. No resend needed."
                        delivered.isNotEmpty() -> "${delivered.size} confirmed in history; $remaining paused for review."
                        else -> "Not found in remote history. Paused for explicit resend or discard."
                    },
                )
            }.onFailure { err ->
                mutable.value = mutable.value.copy(
                    reconciling = false,
                    reconcileMessage = err.message ?: "Could not check remote history.",
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            mutable.value = mutable.value.copy(
                reconciling = false,
                reconcileMessage = e.message ?: "Reconciliation failed.",
            )
        }
    }

    fun sendQueued(itemId: String) = enqueue { session, _ ->
        val view = session.queue.view.value ?: return@enqueue
        session.queue.send(view.queue.key, itemId, confirmedTurn = view.turn)
    }

    fun discardQueued(itemId: String) = enqueue { session, _ ->
        val view = session.queue.view.value ?: return@enqueue
        session.queue.remove(view.queue.key, itemId)
        session.flush()
    }

    internal suspend fun flushPrefs(): Boolean = activePrefs?.flush() ?: true

    internal suspend fun flushSession() {
        val done = CompletableDeferred<Unit>()
        val ch = commands ?: return
        if (!ch.trySend {
            try {
                activeSession?.flush()
            } finally {
                done.complete(Unit)
            }
        }.isSuccess) return
        val handle = runJob?.invokeOnCompletion { done.complete(Unit) }
        try {
            done.await()
        } finally {
            handle?.dispose()
        }
    }
}
