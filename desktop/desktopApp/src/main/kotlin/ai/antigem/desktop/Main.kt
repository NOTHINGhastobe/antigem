package ai.antigem.desktop

import ai.antigem.data.devicelink.hostWindowActive
import ai.antigem.desktop.profile.*
import ai.antigem.desktop.shell.*
import ai.antigem.desktop.theme.DesktopTheme
import ai.antigem.i18n.L
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.*
import java.awt.Desktop
import java.awt.EventQueue
import java.awt.Frame
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest

internal fun compatibleVersion() = requireNotNull(Placement::class.java.getResourceAsStream("/bridge-version.txt"))
    .bufferedReader().use { it.readText().trim() }.also { require(it.isNotEmpty()) }

fun main(args: Array<String>) = application {
    val language = DesktopLanguage.state
    val roots = remember { DesktopRoots.current() }
    val profiles = remember { DesktopProfiles(Preferences(roots)) }
    val file = remember { profiles.preferences.window(Placement.serializer()) }
    val appearanceFile = remember { profiles.preferences.appearance() }
    val appScope = rememberCoroutineScope { Dispatchers.Main.immediate }
    val controller = remember { WorkspaceController(appScope, roots, profiles, compatibleVersion()) }
    DisposableEffect(controller) { onDispose { controller.close() } }
    LaunchedEffect(Unit) {
        val option = args.firstOrNull { it.startsWith("--language=") } ?: return@LaunchedEffect
        if (!DesktopLanguage.apply(option.substringAfter('='))) {
            System.err.println("Could not load the requested AntiGem language. Keeping the current language.")
        }
    }

    var loaded by remember { mutableStateOf<Access<Snapshot<Placement>>?>(null) }
    var appearanceLoaded by remember { mutableStateOf<Access<Snapshot<DesktopAppearancePrefs>>?>(null) }
    LaunchedEffect(Unit) {
        loaded = file.read()
        appearanceLoaded = appearanceFile.read()
    }
    val result = loaded ?: return@application
    val appearanceResult = appearanceLoaded ?: return@application
    val snapshot = (result as? Access.Ready)?.value
    val appearanceSnapshot = (appearanceResult as? Access.Ready)?.value
    val initial = remember { (snapshot?.preferences ?: Placement.initial()).clamp(Placement.desktop()) }
    val initialAppearance = remember { (appearanceSnapshot?.preferences ?: DesktopAppearancePrefs()).normalized() }
    var latest by remember { mutableStateOf(initial) }
    var revision by remember { mutableStateOf(snapshot?.revision) }
    var unavailable by remember { mutableStateOf(result is Access.Problem && result != Access.Problem.MISSING) }
    var appearance by remember { mutableStateOf(initialAppearance) }
    var appearanceRevision by remember { mutableStateOf(appearanceSnapshot?.revision) }
    var appearanceUnavailable by remember {
        mutableStateOf(appearanceResult is Access.Problem && appearanceResult != Access.Problem.MISSING)
    }
    var closing by remember { mutableStateOf(false) }
    val state = rememberWindowState(position = WindowPosition(initial.x.dp, initial.y.dp),
        width = initial.width.dp, height = initial.height.dp)
    // Serialize saves, including the last close. Never overwrite another window's revision.
    LaunchedEffect(Unit) {
        snapshotFlow { latest to closing }.collect { (placement, exiting) ->
            if (!unavailable && (exiting || placement != initial || revision != snapshot?.revision)) {
                when (val saved = file.save(revision, placement)) {
                    is Access.Ready -> revision = saved.value.revision
                    is Access.Problem -> unavailable = true
                }
            }
            if (exiting) exitApplication()
        }
    }
    LaunchedEffect(Unit) {
        snapshotFlow { appearance }.collect { next ->
            if (!appearanceUnavailable && (next != initialAppearance || appearanceRevision != appearanceSnapshot?.revision)) {
                when (val saved = appearanceFile.save(appearanceRevision, next)) {
                    is Access.Ready -> appearanceRevision = saved.value.revision
                    is Access.Problem -> appearanceUnavailable = true
                }
            }
        }
    }
    var frame by remember { mutableStateOf<Frame?>(null) }
    fun captureBounds() {
        val owner = frame ?: return
        if (state.placement != WindowPlacement.Floating || owner.extendedState != Frame.NORMAL) return
        val bounds = owner.bounds
        if (bounds.isEmpty) return
        val clamped = latest.copy(x = bounds.x, y = bounds.y, width = bounds.width, height = bounds.height)
            .clamp(Placement.desktop())
        latest = clamped
        if (bounds.x != clamped.x || bounds.y != clamped.y ||
            bounds.width != clamped.width || bounds.height != clamped.height) {
            owner.setBounds(clamped.x, clamped.y, clamped.width, clamped.height)
        }
    }
    fun quit() {
        if (!closing) {
            controller.close()
            captureBounds()
            closing = true
        }
    }
    DisposableEffect(Unit) {
        val desktop = if (Desktop.isDesktopSupported()) Desktop.getDesktop()
            .takeIf { it.isSupported(Desktop.Action.APP_QUIT_HANDLER) } else null
        desktop?.setQuitHandler { _, response ->
            response.cancelQuit()
            EventQueue.invokeLater { quit() }
        }
        onDispose { desktop?.setQuitHandler(null) }
    }
    Window(
        title = L.settings.shell.antigem,
        resizable = true,
        state = state,
        onCloseRequest = ::quit,
    ) {
        val active = hostWindowActive()
        LaunchedEffect(active) { if (!active) controller.disconnect() }
        DisposableEffect(window) {
            frame = window
            onDispose { frame = null }
        }
        LaunchedEffect(window, active) {
            snapshotFlow { Triple(state.position, state.size, state.placement) }.collectLatest {
                delay(300)
                captureBounds()
            }
        }
        DesktopTheme(
            prefs = appearance,
            languageVersion = language.version,
            rtl = language.rtl,
            window = window,
        ) {
            if (active && !closing) WorkspaceView(
                parent = window,
                controller = controller,
                preferences = profiles.preferences,
                restored = latest,
                warning = if (unavailable || appearanceUnavailable) L.desktopAttach.restore else null,
                appearance = appearance,
                onAppearanceChange = { appearance = it.normalized() },
                selected = { profile, endpoint -> latest = latest.copy(profile = profile.id, peer = profile.peer, endpoint = endpoint) },
                quit = ::quit,
            )
        }
    }
}
