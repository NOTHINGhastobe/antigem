package ai.antigem.ui.settings

import ai.antigem.i18n.L
import ai.antigem.i18n.LanguageManager
import ai.antigem.i18n.LanguageRepo
import ai.antigem.theme.chatPartBackground
import ai.antigem.ui.components.ProvideBouncyOverscroll
import ai.antigem.ui.components.moveTalkBackFocus
import ai.antigem.ui.components.rememberTalkBackOn
import ai.antigem.ui.settings.navigation.SettingsAvailability
import ai.antigem.ui.settings.navigation.SettingsLaunch
import ai.antigem.ui.settings.navigation.SettingsNavigation
import ai.antigem.ui.settings.navigation.SettingsRoute
import ai.antigem.ui.settings.search.*
import android.widget.Toast
import ai.antigem.ui.navigation.BackBranch
import ai.antigem.ui.components.hiddenWhileOffscreen
import android.os.Bundle
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** One visit. The caller binds feature data, actions and any window-specific handoffs. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsScreen(
    launch: SettingsLaunch?,
    availability: SettingsAvailability,
    mcpNames: List<String>,
    windowVisible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable (SettingsRoute, SettingsNavigation) -> Unit,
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
    val index = if (ready) rememberSettingsIndex(availability, mcpNames) else null
    val talkBack = rememberTalkBackOn()
    val view = LocalView.current
    var focusPage by remember { mutableStateOf<SettingsIndexEntry?>(null) }

    fun openResult(entry: SettingsIndexEntry) {
        val route = SettingsRoute.fromSearch(entry.section, entry.page)
        nav.openResult(route) {
            val page = entry.kind == SettingsIndexEntry.Kind.PAGE
            nav.search.target = if (page) null else SearchTarget(entry.section, entry.title, System.nanoTime())
            focusPage = entry.takeIf { page && talkBack }
        }
    }

    // Keep the existing focus timings for now, cancelling a pending announcement on departure.
    LaunchedEffect(focusPage, current, nav.searchOpen, presented) {
        val entry = focusPage ?: return@LaunchedEffect
        if (presented && !nav.searchOpen && current == SettingsRoute.fromSearch(entry.section, entry.page)) {
            delay(400)
            @Suppress("DEPRECATION")
            if (!moveTalkBackFocus(view, SettingsSearchNav.PAGE_TITLE_MARK)) view.announceForAccessibility(entry.title)
        }
        focusPage = null
    }
    if (ready) {
        val pending = nav.search.target
        LaunchedEffect(pending?.token) {
            if (pending != null) {
                delay(4000)
                nav.search.consume(pending.token)
            }
        }
        LaunchedEffect(Unit) { LanguageRepo.prewarm() }
    }

    ProvideBouncyOverscroll {
        Surface(Modifier.fillMaxSize(), color = chatPartBackground()) {
            Column(
                Modifier.fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .windowInsetsPadding(WindowInsets.imeAnimationTarget)
                    .then(if (nav.searchOpen) Modifier.clearAndSetSemantics { } else Modifier)
            ) {
                SettingsTopBar(current, nav)
                AnimatedContent(
                    targetState = activeVisit,
                    transitionSpec = {
                        if (targetState.id > initialState.id) {
                            (slideInHorizontally { it } + fadeIn(tween(220)))
                                .togetherWith(slideOutHorizontally { -it / 4 } + fadeOut(tween(180)))
                        } else {
                            (slideInHorizontally { -it / 4 } + fadeIn(tween(220)))
                                .togetherWith(slideOutHorizontally { it } + fadeOut(tween(180)))
                        }
                    },
                    modifier = Modifier.fillMaxSize().weight(1f),
                    label = "SettingsSectionTransition"
                ) { page ->
                    val active = presented && activeVisit.id == page.id && !nav.searchOpen
                    DisposableEffect(page.id) {
                        onDispose { if (!nav.contains(page.id)) pageStates.removeState(page.id) }
                    }
                    if (availability.allows(page.route.section)) {
                        BackBranch(active) {
                            CompositionLocalProvider(LocalSettingsSearchNav provides (if (active) nav.search else null)) {
                                Box(Modifier.fillMaxSize().hiddenWhileOffscreen(active)) {
                                    pageStates.SaveableStateProvider(page.id) { content(page.route, nav) }
                                }
                            }
                        }
                    }
                }
            }
            AnimatedVisibility(
                visible = nav.searchOpen && presented,
                enter = fadeIn(tween(160)) + slideInVertically(tween(200)) { it / 24 },
                exit = fadeOut(tween(140)),
            ) {
                Column(
                    Modifier.fillMaxSize()
                        .background(chatPartBackground())
                        .pointerInput(Unit) { detectTapGestures { } }
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .windowInsetsPadding(WindowInsets.imeAnimationTarget)
                ) {
                    SettingsSearchScreen(search, index, nav.search, onOpen = ::openResult, onClose = nav::closeSearch)
                }
            }
        }
    }
}

@Composable
private fun rememberSettingsIndex(
    availability: SettingsAvailability,
    mcpNames: List<String>,
): SettingsSearchIndex? {
    val context = LocalContext.current.applicationContext
    val language = LanguageManager.currentId
    val version = LanguageManager.version
    var index by remember(language, version, availability, mcpNames) { mutableStateOf<SettingsSearchIndex?>(null) }
    LaunchedEffect(language, version, availability, mcpNames) {
        index = withContext(Dispatchers.Default) {
            runCatching {
                SettingsSearchData.build(availability::allows, SettingsSearchData.dynamic(context, mcpNames))
            }.getOrNull()
        }
    }
    return index
}
