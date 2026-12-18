package ai.antigem.desktop.shell

import ai.antigem.desktop.profile.*
import ai.antigem.desktop.session.DesktopCodexRegistration
import ai.antigem.desktop.transport.*
import ai.antigem.domain.model.AgentKind
import ai.antigem.i18n.L
import ai.antigem.i18n.L.desktopAttach as T
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import java.awt.Component
import javax.swing.JOptionPane
import javax.swing.JPasswordField
import kotlinx.coroutines.launch

private val accent = Color(0xff186456)
private val muted = Color(0xff52636a)
private val ink = Color(0xff172c32)
private val paper = Color(0xfff3f6f6)

private fun Issue.message() = when (this) {
    Issue.OFFLINE -> T.offline
    Issue.UNAUTHORIZED -> T.unauthorized
    Issue.INCOMPATIBLE -> T.incompatible
    Issue.INVALID -> T.invalid
    Issue.CHANGED -> T.changed
    Issue.LOCKED -> T.locked
    Issue.CREDENTIAL -> T.credential
    Issue.VAULT -> T.vault
    Issue.MISSING -> T.missing
    Issue.BUSY -> T.busy
    Issue.STORAGE -> T.storage
    Issue.PROFILE_VERSION -> T.profileVersion
    Issue.DAMAGED -> T.damaged
    Issue.DENIED -> T.denied
    Issue.RESPONSE -> T.response
    Issue.ACCOUNT -> T.accountChanged
}

// Native password editor keeps the credential out of Compose state, restoration and undo history.
private fun prompt(parent: Component, action: String): ByteArray? {
    val field = JPasswordField(20)
    return try {
        if (JOptionPane.showConfirmDialog(parent, arrayOf(T.token, field), action,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return null
        val chars = field.password
        try {
            if (chars.size != 12 || chars.any { it.code > 127 }) byteArrayOf()
            else ByteArray(chars.size) { chars[it].code.toByte() }
        } finally { chars.fill('\u0000') }
    } finally { field.text = "" }
}

@Composable
private fun Heading(value: String) = Text(value, style = MaterialTheme.typography.h6, fontWeight = FontWeight.SemiBold)

@Composable
private fun Note(value: String) = Text(value, color = muted, style = MaterialTheme.typography.body2)

@Composable
private fun Alert(value: String) = Text(value, color = MaterialTheme.colors.error)

@Composable
private fun Identifier(label: String, value: String) {
    Note(label)
    SelectionContainer {
        Text(value, fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.body2.copy(textDirection = TextDirection.Ltr))
    }
}

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(14.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun Field(label: String, value: String, modifier: Modifier = Modifier.fillMaxWidth(), change: (String) -> Unit) {
    OutlinedTextField(value, change, modifier, label = { Text(label) }, singleLine = true,
        textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr))
}

@Composable
internal fun WorkspaceView(
    parent: Component, controller: WorkspaceController, preferences: Preferences,
    restored: Placement, warning: String?, selected: (ProfileRef, EndpointId) -> Unit, quit: () -> Unit,
) {
    val state by controller.state.collectAsState()
    val focus = LocalFocusManager.current
    val first = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    var saved by remember { mutableStateOf<List<ProfileRef>?>(null) }
    var selection by remember { mutableStateOf<ProfilePreferences?>(null) }
    var peer by remember { mutableStateOf(false) }
    var peerProfile by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var root by remember { mutableStateOf("1") }
    var bridge by remember { mutableStateOf("1234") }
    var hub by remember { mutableStateOf("1235") }
    var ws by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<Issue?>(null) }
    var choosing by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    fun reset(link: Boolean) {
        choosing?.cancel()
        choosing = null
        controller.disconnect()
        problem = null
        selection = null
        peer = link
        peerProfile = ""
        pin = ""
        saved = null
    }
    fun choose(ref: ProfileRef, endpoint: EndpointId? = null) {
        reset(false)
        choosing = scope.launch {
            when (val loaded = preferences.profile(ref).read()) {
                is Access.Problem -> problem = loaded.issue()
                is Access.Ready -> {
                    val value = loaded.value.preferences
                    if (endpoint != null && endpoint != value.endpoint) problem = Issue.CHANGED
                    else {
                        selection = value
                        peer = ref.peer != null
                        if (peer) {
                            peerProfile = ref.id.value
                            pin = value.owner.installation.value
                        }
                        selected(ref, value.endpoint)
                    }
                }
            }
            choosing = null
        }
    }
    LaunchedEffect(Unit) {
        restored.profile?.let { choose(ProfileRef(it, restored.peer), restored.endpoint) }
    }
    LaunchedEffect(state.target, state.attached) {
        val target = state.target ?: return@LaunchedEffect
        if (target is AttachTarget.Local && target.create) return@LaunchedEffect
        if (target is AttachTarget.Peer && !state.attached) return@LaunchedEffect
        val record = preferences.profile(target.reference).read()
        if (record is Access.Ready && controller.state.value.target == target) {
            val value = record.value.preferences
            selection = value
            selected(value.owner.reference(), value.endpoint)
        }
    }
    val busy = state.loading || choosing != null
    fun cancel() {
        choosing?.cancel()
        choosing = null
        controller.disconnect()
    }
    MaterialTheme(colors = lightColors(primary = accent, background = paper, onSurface = ink)) {
        Column(Modifier.fillMaxSize().background(paper).onPreviewKeyEvent { event ->
            when {
                event.type != KeyEventType.KeyDown -> false
                event.key == Key.Tab -> focus.moveFocus(if (event.isShiftPressed) FocusDirection.Previous else FocusDirection.Next)
                event.key == Key.Escape && busy -> { cancel(); true }
                else -> false
            }
        }.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("AntiGem", color = accent, style = MaterialTheme.typography.h5, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                TextButton(onClick = quit) { Text(T.quit) }
            }
            warning?.let { Alert(it) }
            BoxWithConstraints {
                val selector: @Composable () -> Unit = {
                    Panel {
                        LaunchedEffect(Unit) { first.requestFocus() }
                        Heading(T.connections)
                        OutlinedButton(onClick = { reset(false) }, modifier = Modifier.fillMaxWidth().focusRequester(first)) {
                            Text(T.newLocal)
                        }
                        OutlinedButton(onClick = { reset(true) }, modifier = Modifier.fillMaxWidth()) { Text(T.selectPeer) }
                        TextButton(onClick = {
                            reset(false)
                            choosing = scope.launch {
                                when (val list = preferences.savedConnections()) {
                                    is Access.Problem -> problem = list.issue()
                                    is Access.Ready -> saved = list.value
                                }
                                choosing = null
                            }
                        }) { Text(T.saved) }
                        saved?.let { ids ->
                            if (ids.isEmpty()) Note(T.noProfile)
                            ids.forEach { id ->
                                OutlinedButton(onClick = { choose(id) }) {
                                    Column {
                                        Note(if (id.peer == null) T.local else T.peer)
                                        Text(id.id.value, fontFamily = FontFamily.Monospace)
                                        id.peer?.let { Text(it, fontFamily = FontFamily.Monospace) }
                                    }
                                }
                            }
                        }
                        Divider()
                        Note(T.detail)
                        Note(T.version + "  " + controller.version)
                    }
                }
                val body: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Panel {
                            Heading(if (peer) T.peer else T.local)
                            val active = selection
                            if (active != null) Identifier(T.profile, active.owner.profile.value)
                            val route = state.target
                            if (state.attached && route is AttachTarget.Local) {
                                Note("127.0.0.1  ·  " + T.bridge + " " + route.bridge + "  ·  " + T.hub + " " + route.hub)
                            }
                            if (busy) {
                                Note(T.loading)
                                LinearProgressIndicator(Modifier.fillMaxWidth())
                                Button(onClick = { cancel() }) { Text(L.common.cancel) }
                            } else if (state.attached) {
                                state.peer?.let {
                                    Identifier(T.owner, it.owner.local)
                                    Identifier(T.peerId, it.peer)
                                    Note(it.transport)
                                }
                                Button(onClick = controller::disconnect) { Text(T.disconnect) }
                            } else {
                                if (peer) {
                                    Note(T.peerInfo)
                                    if (active == null) {
                                        Field(T.profile, peerProfile) { peerProfile = it.trim().take(37) }
                                        Field(T.peerId, pin) { pin = it.trim().take(65) }
                                    } else Identifier(T.peerId, pin)
                                    Field(T.root, root) { root = it.filter(Char::isDigit).take(2) }
                                } else {
                                    Note(T.localInfo)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Field(T.port, bridge, Modifier.weight(1f)) { bridge = it.filter(Char::isDigit).take(5) }
                                        Field(T.hubPort, hub, Modifier.weight(1f)) { hub = it.filter(Char::isDigit).take(5) }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(ws, { ws = it })
                                        Text(T.switchMode)
                                    }
                                }
                                (problem ?: state.issue)?.let { Alert(it.message()) }
                                fun connect(replace: Boolean) {
                                    problem = null
                                    if (peer) {
                                        val id = runCatching { ProfileId(peerProfile) }.getOrNull()
                                        if (id == null) problem = Issue.INVALID
                                        else controller.attach(AttachTarget.Peer(id, pin, root.toIntOrNull() ?: 0, active?.endpoint))
                                    } else {
                                        val secret = if (active == null || replace)
                                            prompt(parent, if (replace) T.replace else T.save) ?: return else null
                                        controller.attach(AttachTarget.Local(active?.owner?.profile ?: ProfileId.new(),
                                            bridge.toIntOrNull() ?: 0, hub.toIntOrNull() ?: 0, active == null,
                                            if (ws) HubMode.WEBSOCKET else HubMode.HTTP2, active?.endpoint), secret)
                                    }
                                }
                                Button(onClick = { connect(false) }) {
                                    Text(when {
                                        !peer && active == null -> T.save
                                        state.issue != null -> T.retry
                                        else -> T.attach
                                    })
                                }
                                if (!peer && active != null && state.issue in setOf(Issue.CREDENTIAL, Issue.UNAUTHORIZED)) {
                                    OutlinedButton(onClick = { connect(true) }) { Text(T.replace) }
                                }
                            }
                        }
                        if (state.attached) {
                            Status(state, controller::check, if (state.peer == null && DesktopCodexRegistration.enabled) controller::openCodex else null)
                            CodexWorkspacePanel(controller.codex)
                        }
                    }
                }
                if (maxWidth >= 760.dp) {
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        Box(Modifier.width(285.dp)) { selector() }
                        Box(Modifier.weight(1f)) { body() }
                    }
                } else Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { selector(); body() }
            }
        }
    }
}

@Composable
private fun Status(state: WorkspaceState, check: (AgentKind?) -> Unit, openCodex: (() -> Unit)? = null) {
    val linked = state.peer != null
    val idle = !state.listing && state.checking == null
    Panel {
        Heading(T.workspace)
        Detail(T.bridge, T.reachable)
        Detail(T.hub, when (state.hub) {
            HubState.READY -> T.ready
            HubState.STOPPED -> T.stopped
            HubState.STARTING -> T.starting
            HubState.TOKEN_REQUIRED -> T.hubToken
            HubState.ERROR -> T.failed
            null -> state.agents[AgentKind.AGY]?.label() ?: T.unknown
        })
        Detail(T.account, when (state.auth) {
            Authentication.UNKNOWN -> T.unknown
            Authentication.CHECKING -> T.checking
            Authentication.SIGNED_IN -> T.signedIn
            Authentication.SIGNED_OUT -> T.signedOut
            Authentication.REJECTED -> T.rejected
            Authentication.FAILED -> T.failed
            Authentication.PRIVATE -> T.privateState
        })
        Divider()
        Heading(T.agents)
        Note(if (linked) T.peerChecks else T.localChecks)
        if (!linked) Detail("Antigravity", when (state.hub) {
            HubState.READY, HubState.TOKEN_REQUIRED -> T.running
            HubState.STOPPED -> T.stopped
            HubState.STARTING -> T.starting
            else -> T.unknown
        })
        for ((kind, name) in listOf(AgentKind.AGY to "Antigravity", AgentKind.CODEX to "Codex",
            AgentKind.CLAUDE to "Claude Code", AgentKind.OPENCODE to "OpenCode", AgentKind.DSH to "DeepSeek Harness")) {
            if (!linked && kind == AgentKind.AGY) continue
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(name)
                    Note(if (state.checking == kind) T.checking else state.agents[kind]?.label() ?: T.unknown)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (kind == AgentKind.CODEX && openCodex != null) {
                        Button(onClick = openCodex) { Text(L.desktopCodex.open) }
                    }
                    OutlinedButton(onClick = { check(kind) }, enabled = idle) { Text(T.check) }
                }
            }
        }
        state.readIssue?.let { Alert(it.message()) }
        Divider()
        Heading(T.projects)
        OutlinedButton(onClick = { check(null) }, enabled = idle) { Text(if (state.listing) T.checking else T.list) }
        state.projects?.let { names ->
            Note(if (names.isEmpty()) T.empty else T.limit)
            names.forEach { Text(it) }
        }
    }
}

@Composable
private fun Detail(title: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, Modifier.weight(1f))
        Text(value, color = accent, fontWeight = FontWeight.Medium)
    }
}

private fun Availability.label() = when (this) {
    Availability.MISSING -> T.missingAgent
    Availability.INSTALLED -> T.installed
    Availability.STARTING -> T.starting
    Availability.RUNNING -> T.running
    Availability.UNAVAILABLE -> T.unavailable
    Availability.STOPPED -> T.stopped
}
