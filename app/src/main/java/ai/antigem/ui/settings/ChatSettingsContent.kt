package ai.antigem.ui.settings

import ai.antigem.data.daemon.IdeDaemonManager
import ai.antigem.data.debug.DeveloperOptions
import ai.antigem.data.jarvis.JarvisPreferences
import ai.antigem.data.local.LocalServerManager
import ai.antigem.data.preferences.AuthPreferences
import ai.antigem.i18n.L
import ai.antigem.theme.AppFontScale
import ai.antigem.ui.agents.AgentStatusEntry
import ai.antigem.ui.chat.ChatViewModel
import ai.antigem.ui.claude.ClaudeSettingsDeps
import ai.antigem.ui.settings.components.*
import ai.antigem.ui.settings.home.SettingsHome
import ai.antigem.ui.settings.terminal.*
import androidx.lifecycle.viewModelScope
import ai.antigem.ui.settings.appearance.*
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ai.antigem.ui.settings.SettingsSection.*
import ai.antigem.ui.settings.navigation.SettingsAvailability
import ai.antigem.ui.settings.navigation.SettingsLaunch
import ai.antigem.ui.settings.navigation.SettingsRoute
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Feature bindings for the window-owned Settings presentation. Only this boundary and its
 * feature bindings translate ChatViewModel into the legacy pages' inputs. Remove each branch
 * as its feature migrates. The host itself has no dependency on chat or an agent backend.
 */
@Composable
internal fun ChatSettingsContent(
    vm: ChatViewModel,
    floating: Boolean,
    serverDrafts: MutableMap<Long, ai.antigem.ui.settings.connections.ServerDraft>,
    terminalDrafts: MutableMap<Long, TerminalDraft>,
    windowVisible: Boolean,
    launch: SettingsLaunch?,
    agyStatus: AgentStatusEntry?,
    localInstalled: Boolean?,
    chatFontScale: Float,
    onInstallLocalTools: () -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenTeams: (() -> Unit)?,
    onOpenNetworkInspector: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val claude = remember(vm) {
        ClaudeSettingsDeps(vm.claudeAccount, vm.claudeConfig, vm.claudeBackend, vm.claudePrefs)
    }
    // This VM constructs all four backend bindings. Enabled membership controls access.
    val pc = ai.antigem.data.pc.PcConnect
    val activePc = pc.activeId.homeValue()
    val installed = localInstalled ?: if (LocalSettingsReady.current)
        vm.isLocalToolsInstalled.collectAsState(initial = null).value else null
    val access = SettingsAvailability(
        pcActive = pc.enabled.homeValue() && activePc != null && pc.pcs.homeValue().any { it.id == activePc },
        agents = vm.enabledAgents.homeValue(),
        developer = DeveloperOptions.enabled,
        remote = AuthPreferences.currentRemoteMode,
        localInstalled = installed,
        jarvisEnabled = JarvisPreferences.enabled.state.homeValue(),
        voiceAssistant = JarvisPreferences.voiceAssistant.state.homeValue()
    )
    var reaPresetVisit by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Long?>(null) }
    SettingsScreen(launch, access, {
        val servers = vm.mcpServers.homeValue()
        remember(servers) { servers.map { it.name } }
    }, windowVisible, onDismiss, serverDrafts, terminalDrafts) { visit, nav ->
        val route = visit.route
        SideEffect { serverDrafts.keys.removeAll { !nav.contains(it) } }
        SideEffect { terminalDrafts.keys.removeAll { !nav.contains(it) } }
        val bg = ai.antigem.ui.settings.components.settingsCardColor()
        val border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
        val section = route.section
        val rea = { nav.openPrerequisite(REA) }
        val groups = { nav.openPrerequisite(REA_GROUPS) }
        val adb = { nav.open(ADB_CONNECT) }
        val plugins = { nav.open(WEBVIEW_EXTENSIONS) }
        SettingsDestination(route, access.remote, reaPresetVisit == visit.id) { destination, chroot ->
            when (destination) {
                TERMUX_ONLY -> ai.antigem.ui.settings.chroot.TermuxOnlyNotice(
                    section.title, note = if (section == BACKUPS) L.settings.dialog.theUbuntuChrootHasItsOwn else null
                ) { nav.open(SERVERS) }
                MAIN -> SettingsHome(access, nav::open)
                AGENTS, CONNECTIONS, DEVICE_TOOLS, EXTENSIONS, DATA_RECOVERY, ABOUT_HELP,
                CHAT_NAVIGATION, HOME_SCREEN, FLOATING_PILLS ->
                    ai.antigem.ui.settings.home.SettingsDirectory(section, access, nav::open) {
                        if (section == CONNECTIONS) ai.antigem.ui.settings.connections.RuntimeSummary(vm.isBridgeOnline.homeValue(), vm.isServerOnline.homeValue())
                        else ai.antigem.ui.settings.chat.LayoutKey(section, vm.chatHeaderItems.homeValue(), floating,
                            vm.isDevModeEnabled.homeValue(), vm.floatingSwitcherHandleIcon.homeValue(),
                            vm.floatingSwitcherItems.homeValue(), vm.floatingSwitcherOrientation.homeValue())
                    }
                NOTIFICATIONS -> ai.antigem.ui.settings.notifications.NotificationsPage(nav::open)
                LANGUAGE, LANGUAGE_STORE, LANGUAGE_CREATE -> LanguageScreen(section, nav::open) { nav.open(SettingsRoute.LanguageTexts(it)) }
                LANGUAGE_TEXTS -> ai.antigem.ui.settings.language.LanguageTextsScreen((route as SettingsRoute.LanguageTexts).id,
                    onGone = { nav.missingEntity(visit.id) }) {
                    nav.open(SettingsRoute.LanguageTexts(it))
                }
                PETS, MY_PETS, PET_ADD, PET_BEHAVIOR, PET_OUTSIDE, PET_POWER, PET_STORE, PET_EDIT ->
                    PetDestination(route, nav::open, { nav.open(SettingsRoute.Pet(it)) }, nav::done,
                        { if (nav.visit.id == visit.id && !nav.searchOpen) nav.back() },
                        { nav.missingEntity(visit.id) })
                THEMES -> ThemesPage(vm.themeMode.homeValue(), vm::setThemeMode)
                APPEARANCE -> AppearancePage(nav::open)
                GLASS_MOTION -> GlassMotionPage()
                CUSTOM_FONTS -> CustomFontsPage(chatFontScale, nav.caller(visit.id) in setOf(TERMINAL, TERMINAL_TEXT))
                TEXT_SIZE -> TextSizePage(
                    vm.chatFontScale.collectAsState(initial = chatFontScale).value, vm::setChatFontScale, nav.caller(visit.id) == CHAT_NAVIGATION
                ) { scale ->
                    vm.setAppFontScale(scale)
                    AppFontScale.restart(context)
                }
                CHAT_JUMP -> ai.antigem.ui.settings.chat.JumpButtonPage { nav.back() }
                MESSAGE_DETAILS, AGENT_STEPS, CHAT_LINKS, AGENT_PICKER, CHAT_HEADER, CHAT_SIDEBAR -> ai.antigem.ui.settings.chat.ChatNavigationPage(
                    section = section,
                    floating = floating, telemetry = vm.isDevModeEnabled.homeValue(),
                    chatHeaderItems = vm.chatHeaderItems.homeValue(),
                    onSetChatHeaderItems = vm::setChatHeaderItems,
                    groupAgentSteps = vm.groupAgentSteps.homeValue(),
                    onToggleGroupAgentSteps = vm::setGroupAgentSteps,
                    groupStepsMin = vm.groupStepsMin.homeValue(),
                    onSetGroupStepsMin = vm::setGroupStepsMin,
                    showMessageStats = vm.showMessageStats.homeValue(),
                    onToggleShowMessageStats = vm::setShowMessageStats
                )
                PILL_HANDLE, PILL_PAGES, PILL_OVERVIEW, PILL_POSITION -> ai.antigem.ui.settings.chat.FloatingPillsSubScreen(
                    section = section, open = nav::open,
                    floatingSwitcherOrientation = vm.floatingSwitcherOrientation.homeValue(),
                    floatingSwitcherItems = vm.floatingSwitcherItems.homeValue(),
                    floatingSwitcherAutoCollapseSec = vm.floatingSwitcherAutoCollapseSec.homeValue(),
                    floatingSwitcherHandleIcon = vm.floatingSwitcherHandleIcon.homeValue(),
                    onSetFloatingSwitcherOrientation = vm::setFloatingSwitcherOrientation,
                    onSetFloatingSwitcherHandleIcon = vm::setFloatingSwitcherHandleIcon,
                    onSetFloatingSwitcherItems = vm::setFloatingSwitcherItems,
                    onSetFloatingSwitcherAutoCollapseSec = vm::setFloatingSwitcherAutoCollapseSec,
                    onResetFloatingSwitcherPosition = vm::resetFloatingSwitcherPosition
                )
                APP_RESET -> ai.antigem.ui.settings.connections.ResetPage()
                SERVERS, SERVER_ADDRESSES, SERVER_SSH, SERVER_CONTROL, SERVER_FORWARDS, SERVER_SECURITY, SERVER_PATHS ->
                    ai.antigem.ui.settings.connections.ServerPage(vm, nav, visit, onInstallLocalTools)
                UBUNTU_CHROOT, UBUNTU_SESSION, UBUNTU_STORAGE, UBUNTU_NETWORK, UBUNTU_PACKAGES, UBUNTU_BACKUP, UBUNTU_MAINTENANCE -> ai.antigem.ui.settings.chroot.ChrootManageScreen(
                    section = section,
                    open = { page, path -> nav.open(SettingsRoute.Ubuntu(path, page)) },
                    link = nav::open,
                    path = (route as SettingsRoute.Ubuntu).path,
                    onOpenTerminal = onOpenTerminal,
                    onDeleted = { if (nav.visit.id == visit.id) nav.open(SERVERS) }
                )
                CONNECT_PC -> ai.antigem.ui.pc.ConnectPcScreen(onTerminal = onOpenTerminal)
                WEBVIEW_EXTENSIONS -> WebViewExtensionsScreen(onChanged = { vm.refreshMcpServers() })
                SLASH_COMMANDS -> CustomSlashCommandsScreen()
                LOCAL -> ai.antigem.ui.local.LocalAgentSettingsScreen()
                PROJECT_CHECKPOINTS -> ai.antigem.ui.checkpoint.ProjectCheckpointsScreen()
                MCP -> LegacyMcpPage(vm, nav, bg, border)
                SKILLS_PLUGINS -> LegacySkillsPage(vm, bg, border)
                TERMINAL, TERMINAL_TEXT, TERMINAL_SESSIONS, TERMINAL_KEYBOARD, TERMINAL_KEYS,
                TERMINAL_CONNECTION, TERMINAL_GESTURES -> TerminalPage(
                    section, remember(visit.id) { terminalDrafts.getOrPut(visit.id) { TerminalDraft() } },
                    vm.authPreferences, vm.viewModelScope, vm::setUseSshTerminal, nav::open
                ) { if (nav.visit.id == visit.id && !nav.searchOpen) onOpenTerminal() }
                TERMINAL_LINUX -> LinuxIntegrations(chroot == true, nav::open)
                TERMUX_SUPPORT -> TermuxSupport(nav::open)
                TERMUX_API -> TermuxApiPage(nav::open)
                X11_DESKTOP -> X11DesktopPage(nav::open)
                BACKUPS -> BackupsSubScreen(
                    isServerOnline = vm.isServerOnline.homeValue() == true,
                    isBridgeOnline = vm.isBridgeOnline.homeValue() == true,
                    cardBg = bg,
                    cardBorder = border,
                    onStopServer = { LocalServerManager.stopServer() }
                )
                DATA_PROTECTION -> DataProtectionSubScreen(cardBg = bg, cardBorder = border)
                COMMANDS -> LegacyCommandsPage(vm, bg, border, active = LocalSettingsPresented.current)
                DIAGNOSTICS -> DiagnosticsSubScreen(
                    isFloatingDiagnosticsEnabled = vm.isFloatingDiagnosticsEnabled.homeValue(),
                    onToggleFloatingDiagnostics = vm::setFloatingDiagnosticsEnabled,
                    isNetworkInspectorEnabled = vm.isNetworkInspectorEnabled.homeValue(),
                    onToggleNetworkInspector = vm::setNetworkInspectorEnabled,
                    isFloatingNetworkInspectorEnabled = vm.isFloatingNetworkInspectorEnabled.homeValue(),
                    onToggleFloatingNetworkInspector = vm::setFloatingNetworkInspectorEnabled,
                    onOpenNetworkInspector = onOpenNetworkInspector,
                    cardBg = bg,
                    cardBorder = border
                )
                AGENT_SELECTION -> ai.antigem.ui.agents.AgentsSettingsPage(
                    enabled = access.agents,
                    isApplying = vm.isApplyingAgents.homeValue(),
                    onApply = vm::applyAgents,
                )
                GLOBAL_CONTEXT -> GlobalContextScreen()
                EGM -> EgmScreen(bg, border)
                MESSAGE_QUEUE -> ai.antigem.ui.settings.chat.MessageQueueSettings(vm.messageQueue)
                AGENT_MEMORY -> AgentMemoryScreen(onOpenHistory = { nav.open(AGENT_HISTORY) })
                AGENT_HISTORY -> AgentHistoryScreen()
                STEM_RENDERING, STEM_BUNDLE, STEM_INSTRUCTIONS -> StemRenderingScreen(section, nav::open)
                TEAMS -> ai.antigem.ui.teams.TeamsSettingsContent(vm, Modifier.fillMaxSize(), onOpenTeams)
                JARVIS -> ai.antigem.ui.jarvis.JarvisSettingsScreen(bg, border) { page ->
                    nav.open(SettingsSection.entries.first { it.jarvisPage == page })
                }
                JARVIS_AGENT, JARVIS_PERSONALITY, JARVIS_SETUP, JARVIS_WAKE, JARVIS_LISTEN,
                JARVIS_VOICE, JARVIS_TASKS, JARVIS_APPROVALS, JARVIS_SCREEN, JARVIS_CHAT ->
                    ai.antigem.ui.jarvis.JarvisSettingsSectionPage(section.jarvisPage!!, bg, border)
                ANTIGRAVITY -> AntigravitySettingsMenu(nav::open)
                AGY_CLI -> LegacyCardColumn {
                    ai.antigem.ui.agents.AgyCliCard()
                    val auth = vm.agyAuthInfo.homeValue()
                    ai.antigem.ui.agents.AgyAccountCard(agyStatus, auth, { vm.logoutFromAgyHub() }, { vm.cancelAgyLogin() })
                    ai.antigem.ui.agents.AgyAccountsCard(agyStatus, auth)
                    ai.antigem.ui.agents.AgyHubConnectionCard()
                    ai.antigem.ui.agents.AgyTelemetryCard()
                    ai.antigem.ui.agents.AgyBrowserAccessCard()
                    ai.antigem.ui.agents.AgyUninstallCard()
                }
                AGY_CLOUD -> LegacyCardColumn { ai.antigem.ui.cloud.AgyCloudSettingsCard() }
                AGY_VOICE -> LegacyCardColumn { ai.antigem.ui.voice.AgyVoiceCallSettingsCard() }
                HOME_TERMINAL -> LegacyCardColumn { LauncherSettings() }
                HOME_WIDGETS, HOME_LOOK, HOME_CHATS, HOME_MENU, HOME_SCRIPTS, HOME_SECURITY ->
                    LegacyCardColumn { ai.antigem.ui.homescreen.HomeScreenSettingsCard(section, nav::open) }
                FILE_PICKER -> LegacyCardColumn { ai.antigem.ui.files.FilePickerSettingsCard() }
                CLAUDE -> ai.antigem.ui.claude.ClaudeSettingsGroup { nav.open(SettingsRoute.Claude(it)) }
                OPENCODE -> ai.antigem.ui.opencode.OpenCodeSettingsGroup { nav.open(SettingsRoute.OpenCode(it)) }
                CODEX -> ai.antigem.ui.codex.CodexSettingsGroup { nav.open(SettingsRoute.Codex(it)) }
                DSH -> ai.antigem.ui.dsh.DshSettingsGroup { nav.open(SettingsRoute.Dsh(it)) }
                CLAUDE_PAGE -> ai.antigem.ui.claude.ClaudeSettingsScreen(claude, (route as SettingsRoute.Claude).page, rea, groups)
                OPENCODE_PAGE -> ai.antigem.ui.opencode.OpenCodeSettingsScreen(vm.openCodeBackend, (route as SettingsRoute.OpenCode).page, rea, groups)
                CODEX_PAGE -> ai.antigem.ui.codex.CodexSettingsScreen(vm.codexBackend, (route as SettingsRoute.Codex).page, rea, groups)
                DSH_PAGE -> ai.antigem.ui.dsh.DshSettingsScreen(vm.dshBackend, (route as SettingsRoute.Dsh).page, rea, groups)
                UTILITIES -> Unit // Empty compatibility ID, excluded by SettingsAvailability.
                GITHUB, GITHUB_ACCOUNT, GITHUB_IDENTITY, GITHUB_REPOS -> GitHubScreen(section, nav::open) { project ->
                    if (nav.visit.id != visit.id || nav.searchOpen) return@GitHubScreen
                    IdeDaemonManager.setActiveProject(project)
                    vm.onProjectChanged(project.path)
                    nav.done()
                }
                ADB_CONNECT -> AdbConnectScreen(bg, border)
                ANDROID_AUTOMATION -> AndroidAutomationScreen(bg, border, adb) { SetupAgents(access, nav::open) }
                NETWORK_INTERCEPTOR -> NetcapSettingsScreen(bg, border)
                REA -> ReaScreen(bg, border, onOpenTerminalSetup = { nav.open(TERMINAL) },
                    agentLinks = {
                        SetupAgents(access) { target ->
                            val from = nav.visit.id
                            nav.open(target)
                            if (nav.current == target && nav.visit.id > from) reaPresetVisit = nav.visit.id
                        }
                    }, onOpenGroups = groups, onOpenAdbConnect = adb, onOpenPlugins = plugins)
                ANDROID_DEV -> AndroidDevScreen(bg, border, onOpenTerminalSetup = { nav.open(TERMINAL) }, onOpenAdbConnect = adb, onOpenPlugins = plugins)
                REA_GROUPS -> ReaGroupsScreen(bg, border, onOpenRea = { nav.open(REA) },
                    editing = (route as? SettingsRoute.ReaGroup)?.id,
                    onOpenGroup = { nav.open(SettingsRoute.ReaGroup(it)) },
                    onMissingGroup = { if (nav.visit.id == visit.id) nav.back() })
                ABOUT -> AboutSubScreen(bg, border) { nav.open(CHANGELOG) }
                CHANGELOG -> ChangelogScreen(bg, border)
                UPDATES -> UpdateSettingsScreen(bg, border)
                DEVELOPER -> DeveloperOptionsScreen(
                    cardBg = bg,
                    cardBorder = border,
                    onNavigate = nav::open,
                    onTurnedOff = { nav.open(MAIN) },
                    onCloseSettings = nav::done
                )
                DEV_LOGS -> DeveloperLogScreen(bg, border)
                DEV_RUNTIME -> DeveloperRuntimeScreen(bg, border)
                TROUBLESHOOT -> TroubleshootScreen(bg, border, nav::open)
                DONATE -> ai.antigem.ui.donate.DonatePage(cardBg = bg, cardBorder = border)
            }
        }
    }
}

/** Pages with their own inset-aware list draw edge to edge. Keep other legacy forms below the measured bar. */
@Composable
private fun SettingsDestination(
    route: SettingsRoute,
    remote: Boolean,
    openReaPreset: Boolean,
    render: @Composable (SettingsSection, Boolean?) -> Unit
) {
    val section = route.section
    val needsRuntime = !remote && ai.antigem.BuildConfig.HAS_CHROOT &&
        (section == TERMINAL_LINUX || section.termuxOnly)
    var chroot by remember(needsRuntime) { mutableStateOf<Boolean?>(if (needsRuntime) null else false) }
    if (needsRuntime && LocalSettingsReady.current) LaunchedEffect(section) {
        chroot = withContext(Dispatchers.IO) { ai.antigem.data.local.chroot.ChrootManager.isActiveNow() }
    }
    val target = when {
        section == TERMINAL_LINUX && chroot != null -> TERMINAL_LINUX
        chroot == null -> {
            LegacySettingsBody { androidx.compose.material3.Text(L.common.loading, Modifier.padding(16.dp)) }
            return
        }
        chroot == true -> TERMUX_ONLY
        else -> section
    }
    CompositionLocalProvider(LocalReaPreset provides openReaPreset) {
        when (target) {
            SERVER_ADDRESSES, SERVER_SSH, SERVER_CONTROL, SERVER_FORWARDS, SERVER_SECURITY, SERVER_PATHS, UBUNTU_SESSION, UBUNTU_STORAGE, UBUNTU_NETWORK, UBUNTU_PACKAGES, UBUNTU_BACKUP, UBUNTU_MAINTENANCE, GITHUB_ACCOUNT, GITHUB_IDENTITY, GITHUB_REPOS, APP_RESET, CONNECT_PC, UBUNTU_CHROOT, GITHUB,
            TERMUX_ONLY, MAIN, AGENTS, CONNECTIONS, DEVICE_TOOLS, EXTENSIONS, DATA_RECOVERY, ABOUT_HELP, NOTIFICATIONS,
            MESSAGE_DETAILS, AGENT_STEPS, CHAT_LINKS, AGENT_PICKER, CHAT_HEADER, CHAT_SIDEBAR, CHAT_JUMP,
            PILL_HANDLE, PILL_PAGES, PILL_OVERVIEW, PILL_POSITION,
            LANGUAGE_STORE, LANGUAGE_CREATE,
            HOME_WIDGETS, HOME_LOOK, HOME_CHATS, HOME_MENU, HOME_SCRIPTS, HOME_TERMINAL, HOME_SECURITY,
            MESSAGE_QUEUE, STEM_RENDERING, STEM_BUNDLE, STEM_INSTRUCTIONS, CHAT_NAVIGATION, THEMES, TEXT_SIZE, GLASS_MOTION, CUSTOM_FONTS, APPEARANCE, FLOATING_PILLS, TERMUX_SUPPORT, TERMUX_API, TERMINAL,
            TERMINAL_TEXT, TERMINAL_SESSIONS, TERMINAL_KEYBOARD, TERMINAL_KEYS,
            TERMINAL_CONNECTION, TERMINAL_GESTURES, TERMINAL_LINUX, X11_DESKTOP,
            LANGUAGE, LANGUAGE_TEXTS, PETS, MY_PETS, PET_ADD, PET_BEHAVIOR, PET_OUTSIDE, PET_POWER, PET_EDIT, PET_STORE, REA, REA_GROUPS, ANDROID_DEV, ANDROID_AUTOMATION, NETWORK_INTERCEPTOR, ADB_CONNECT, SERVERS, TEAMS, OPENCODE_PAGE,
            ANTIGRAVITY, CLAUDE, CODEX, DSH, OPENCODE, AGY_CLI, AGY_VOICE, AGY_CLOUD, HOME_SCREEN,
            SLASH_COMMANDS, FILE_PICKER, BACKUPS, DATA_PROTECTION, COMMANDS, DIAGNOSTICS, ABOUT -> render(target, chroot)
            else -> {
                val customScroll = when (route) {
                    is SettingsRoute.Claude -> route.page != ai.antigem.ui.claude.ClaudeSettingsPage.PLUGINS
                    is SettingsRoute.Codex -> route.page !in listOf(ai.antigem.ui.codex.CodexSettingsPage.PLUGINS,
                        ai.antigem.ui.codex.CodexSettingsPage.PROVIDERS)
                    is SettingsRoute.Dsh -> route.page !in listOf(ai.antigem.ui.dsh.DshSettingsPage.PLUGINS,
                        ai.antigem.ui.dsh.DshSettingsPage.PROVIDERS)
                    else -> false
                }
                if (customScroll) render(target, chroot) else LegacySettingsBody { render(target, chroot) }
            }
        }
    }
}

@Composable
private fun LegacyCardColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().settingsScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}
