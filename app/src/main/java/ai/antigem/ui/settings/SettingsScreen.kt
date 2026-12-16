package ai.antigem.ui.settings

import ai.antigem.i18n.L
import ai.antigem.i18n.LanguageManager
import ai.antigem.ui.settings.components.*
import ai.antigem.ui.settings.navigation.ServerLeaveDialog
import androidx.compose.material3.MaterialTheme
import ai.antigem.ui.components.moveTalkBackFocus
import ai.antigem.ui.components.rememberTalkBackOn
import ai.antigem.ui.settings.navigation.SettingsAvailability
import ai.antigem.ui.settings.navigation.SettingsLaunch
import ai.antigem.ui.settings.navigation.SettingsNavigation
import ai.antigem.ui.settings.navigation.SettingsRoute
import ai.antigem.ui.settings.search.*
import android.widget.Toast
import ai.antigem.ui.navigation.BackBranch
import android.os.Bundle
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.input.key.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** One visit. The caller binds feature data, actions and any window-specific handoffs. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsScreen(
    launch: SettingsLaunch?,
    availability: SettingsAvailability,
    mcpNames: @Composable () -> List<String>,
    windowVisible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable (ai.antigem.ui.settings.navigation.SettingsVisit, SettingsNavigation) -> Unit,
) {
    val context = LocalContext.current
    val presented = windowVisible && LocalSettingsPresented.current && launch != null
    val ready = LocalSettingsReady.current && presented
    val access by rememberUpdatedState(availability)
    val dismiss by rememberUpdatedState(onDismiss)
    val searchVisible = rememberSaveable { mutableStateOf(false) }
    val waitingForInstallState = launch?.route?.section == SettingsSection.BACKUPS && availability.localInstalled == null
    fun createNavigation() = SettingsNavigation(
            initial = launch?.route?.takeIf { waitingForInstallState || availability.allows(it.section) } ?: SettingsRoute.Home,
            searchVisible = searchVisible,
            allowed = { access.allows(it) },
            unavailable = { Toast.makeText(context, L.settings.dialog.pageUnavailable, Toast.LENGTH_SHORT).show() },
            dismiss = { dismiss() }
        )
    val nav = rememberSaveable(saver = Saver<SettingsNavigation, Bundle>(
        save = { it.save() },
        restore = { saved -> createNavigation().apply { restore(saved, launch) } }
    )) { createNavigation() }
    val pageStates = rememberSaveableStateHolder()
    LaunchedEffect(launch, presented, waitingForInstallState) {
        if (presented && launch != null && !waitingForInstallState) nav.receive(launch)
    }
    val current = nav.current
    if (presented && !availability.allows(current.section) &&
        !(current.section == SettingsSection.BACKUPS && availability.localInstalled == null)
    ) LaunchedEffect(current) { nav.invalidate() }
    if (presented && nav.confirmingLeave) ServerLeaveDialog(nav)
    val window = ai.antigem.ui.navigation.LocalWindowNavigation.current
    val windowVisit = window.visitId
    val activeVisit = nav.visit
    val searching = nav.searchOpen
    val stillPresented by rememberUpdatedState(presented)
    PredictiveBackHandler(enabled = presented) { events ->
        window.preview.track(events, window.history, windowVisit, nav.atRoot && !searching && !nav.serversUnsaved)
        if (stillPresented && windowVisit == window.visitId && activeVisit.id == nav.visit.id && searching == nav.searchOpen) nav.back()
    }

    val search = rememberSettingsSearchState()
    var settledId by remember { mutableLongStateOf(activeVisit.id) }
    val settled = ready && settledId == activeVisit.id
    val index = rememberSettingsIndex(availability, settled && searching, mcpNames)
    val searchFocus = remember(activeVisit.id) { FocusRequester() }
    var returnToSearch by remember { mutableStateOf<Long?>(null) }
    val talkBack = rememberTalkBackOn()
    val view = LocalView.current
    var focusPage by remember { mutableStateOf<SettingsIndexEntry?>(null) }

    LaunchedEffect(searching, presented, activeVisit.id) {
        if (searching && presented) returnToSearch = activeVisit.id
        if (!searching && presented && returnToSearch != null) {
            if (returnToSearch == activeVisit.id) {
                withFrameNanos { }
                searchFocus.requestFocus()
                if (talkBack) moveTalkBackFocus(view, SettingsSearchNav.SEARCH_MARK)
            }
            returnToSearch = null
        }
    }

    fun openResult(entry: SettingsIndexEntry) {
        val route = SettingsRoute.fromSearch(entry.section, entry.page)
        nav.openResult(route) {
            val page = entry.kind == SettingsIndexEntry.Kind.PAGE
            nav.search.target = if (page) null else SearchTarget(entry.section, entry.title, System.nanoTime())
            focusPage = entry.takeIf { page && talkBack }
        }
    }

    LaunchedEffect(focusPage, current, searching, settled) {
        val entry = focusPage ?: return@LaunchedEffect
        if (!settled) return@LaunchedEffect
        if (!searching && current == SettingsRoute.fromSearch(entry.section, entry.page)) {
            withFrameNanos { }
            @Suppress("DEPRECATION")
            if (!moveTalkBackFocus(view, SettingsSearchNav.PAGE_TITLE_MARK)) view.announceForAccessibility(entry.title)
        }
        focusPage = null
    }
    // The mounted row consumes its own token. A new route or search clears a stale target.
    val surface = MaterialTheme.colorScheme.surface
    Surface(Modifier.fillMaxSize(), color = surface) {
        SettingsPages(activeVisit) { page, stationary ->
            val foreground = activeVisit.id == page.id
            val active = presented && foreground && !searching && !nav.confirmingLeave
            if (foreground) SideEffect { settledId = if (stationary) page.id else -1L }
            DisposableEffect(page.id) {
                onDispose { if (!nav.contains(page.id)) pageStates.removeState(page.id) }
            }
            fun ownsPage() = active && nav.visit.id == page.id && !nav.searchOpen
            BackBranch(active) {
                pageStates.SaveableStateProvider(page.id) {
                    CompositionLocalProvider(LocalSettingsSearchNav provides if (active) nav.search else null) {
                        SettingsScaffold(
                            title = page.route.title,
                            searchFocus = if (foreground) searchFocus else remember { FocusRequester() },
                            active = active, settled = stationary,
                            back = { if (ownsPage()) nav.back() },
                            close = { if (ownsPage()) nav.done() },
                            search = { if (ownsPage()) nav.openSearch() }
                        ) {
                            if (availability.allows(page.route.section)) content(page, nav)
                        }
                    }
                }
            }
        }
        if (searching && presented) {
            Box(Modifier.fillMaxSize().background(surface)
                .pointerInput(Unit) { detectTapGestures { } }
                .onPreviewKeyEvent {
                    if (it.key != Key.Escape) false else {
                        if (it.type == KeyEventType.KeyUp) nav.closeSearch()
                        true
                    }
                }
                .windowInsetsPadding(WindowInsets.safeDrawing).imePadding()
            ) {
                SettingsSearchScreen(search, index, nav.search, onOpen = ::openResult, onClose = nav::closeSearch)
            }
        }
    }
}

@Composable
private fun rememberSettingsIndex(
    availability: SettingsAvailability,
    requested: Boolean,
    names: @Composable () -> List<String>
): SettingsSearchIndex? {
    val context = LocalContext.current.applicationContext
    val language = LanguageManager.currentId
    val version = LanguageManager.version
    var cached by remember(language, version, availability) {
        mutableStateOf<Pair<List<String>, SettingsSearchIndex>?>(null)
    }
    if (!requested) return null
    val mcpNames = names()
    if (cached?.first == mcpNames) return cached?.second
    LaunchedEffect(language, version, availability, mcpNames) {
        val result = withContext(Dispatchers.Default) {
            runCatching { SettingsSearchData.build(availability::allows, SettingsSearchData.dynamic(context, mcpNames)) }
        }
        result.onSuccess { cached = mcpNames to it }
            .onFailure { Toast.makeText(context, L.settings.shell.searchFailed, Toast.LENGTH_SHORT).show() }
    }
    return null
}
