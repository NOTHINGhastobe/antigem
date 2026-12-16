package ai.antigem.ui.navigation

import ai.antigem.AppViewMode
import ai.antigem.theme.EtaSurface
import ai.antigem.theme.LocalBaseScheme
import ai.antigem.ui.chat.*
import ai.antigem.ui.components.NetworkInspectorDialog
import ai.antigem.ui.components.hiddenWhileOffscreen
import ai.antigem.ui.settings.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout

internal val LocalDrawerSlide = compositionLocalOf<HistorySettingsSlide?> { null }

@Composable
internal fun WindowContent(
    nav: WindowNavigation,
    vm: ChatViewModel,
    covered: Boolean,
    content: @Composable () -> Unit
) {
    WindowBack(nav, covered)
    ChatSettingsRequests(vm, !covered, nav.history.floating) { nav.settings(it) }
    // Only animate a drawer exit when the owning Settings visit was popped.
    // Covering that visit with Terminal, Teams or a second Chat just suspends it.
    val entry = nav.history.top
    var drawerOwner by remember { mutableStateOf<Long?>(null) }
    if (entry.fromDrawer) SideEffect { drawerOwner = entry.id }
    val transition = historySettingsSlide(entry.fromDrawer)
    val slide = transition.takeIf {
        entry.fromDrawer || (nav.history.activeMode == AppViewMode.CHAT &&
            nav.history.settingsVisits.none { it.id == drawerOwner })
    }
    CompositionLocalProvider(
        LocalWindowNavigation provides nav,
        LocalDrawerSlide provides slide,
        content = content
    )
}

/** Above the retained panes and below the overview. The spare slot is also the drawer's
 * idle preparation slot. A suspended caller remains measured but is never placed. */
@Composable
internal fun WindowSettingsLayer(vm: ChatViewModel, covered: Boolean) {
    val nav = LocalWindowNavigation.current
    val sessions = nav.history.settingsVisits
    for (index in 0..sessions.size) key(index) {
        val session = sessions.getOrNull(index)
        val foreground = session != null && session.id == nav.visitId
        val suspended = session != null && !foreground
        val spare = session == null && nav.history.activeMode == AppViewMode.CHAT
        val fromDrawer = session?.fromDrawer == true
        val slide = when {
            suspended && fromDrawer -> remember {
                HistorySettingsSlide(mutableStateOf(1f), mutableStateOf(1f), 1f, true)
            }
            (foreground && fromDrawer) || spare -> LocalDrawerSlide.current
            else -> null
        }
        val active = foreground && !covered
        var install by remember { mutableStateOf(false) }
        var inspector by remember { mutableStateOf(false) }
        if (session == null) SideEffect {
            install = false
            inspector = false
        }
        val pane = nav.drawer.takeIf { spare && nav.prepareHome && !covered }
        val ownerId = session?.id
        // Keep the exiting content through its last frame. A rapid reopen gets a fresh local root.
        var slotId by remember { mutableLongStateOf(ownerId ?: nav.history.nextVisitId) }
        val contentId = ownerId ?: if (pane != null && slide == null) nav.history.nextVisitId else slotId
        if (ownerId != null && ownerId != slotId) SideEffect { slotId = ownerId }
        val openTerminal = {
            if (active && ownerId == nav.visitId) nav.open(AppViewMode.TERMINAL)
        }
        BackBranch(active || (spare && slide != null && !covered)) {
            Box(Modifier.fillMaxSize().settingsLayer(nav, session).hiddenWhileOffscreen(active).layout { measurable, constraints ->
                val page = measurable.measure(constraints)
                layout(page.width, page.height) {
                    if (!suspended || (session?.id == nav.history.caller?.id && nav.preview.offset(nav.visitId) != 0f)) {
                        page.place(0, 0)
                    }
                }
            }) {
                ChatSettingsOverlay(visible = session != null, slide = slide, pane = pane) {
                    CompositionLocalProvider(
                        LocalSettingsReady provides (active && LocalSettingsReady.current),
                        ai.antigem.ui.components.LocalCoveredForTalkBack provides !active,
                        LocalSettingsPresented provides active
                    ) {
                        EtaSurface(LocalBaseScheme.current) {
                            key(contentId) {
                                ChatSettingsContent(
                                    vm = vm,
                                    windowVisible = active,
                                    launch = session?.settings,
                                    agyStatus = nav.agyStatus,
                                    localInstalled = nav.installed,
                                    useSshTerminal = nav.useSsh,
                                    chatFontScale = nav.chatScale,
                                    onInstallLocalTools = { if (active) install = true },
                                    onOpenTerminal = openTerminal,
                                    onOpenTeams = if (nav.history.floating) null else ({
                                        if (active && ownerId == nav.visitId) nav.open(AppViewMode.TEAMS)
                                    }),
                                    onOpenNetworkInspector = { if (active) inspector = true },
                                    onDismiss = { if (ownerId != null && active) nav.back(ownerId) }
                                )
                            }
                        }
                    }
                }
            }
        }
        if (active && install) LocalToolsInstallDialog(
            authPreferences = vm.authPreferences,
            onOpenTerminal = openTerminal,
            onDismiss = { install = false }
        )
        if (active && inspector) NetworkInspectorDialog(onDismiss = { inspector = false })
    }
}
