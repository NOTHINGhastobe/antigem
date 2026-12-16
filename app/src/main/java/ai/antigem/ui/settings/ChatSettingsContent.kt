package ai.antigem.ui.settings

import ai.antigem.data.daemon.IdeDaemonManager
import ai.antigem.data.debug.DeveloperOptions
import ai.antigem.data.jarvis.JarvisPreferences
import ai.antigem.data.local.LocalServerManager
import ai.antigem.data.preferences.AuthPreferences
import ai.antigem.i18n.L
import ai.antigem.theme.AppColors
import ai.antigem.theme.AppFontScale
import ai.antigem.ui.agents.AgentStatusEntry
import ai.antigem.ui.chat.ChatViewModel
import ai.antigem.ui.claude.ClaudeSettingsDeps
import ai.antigem.ui.components.bouncyVerticalScroll
import ai.antigem.ui.components.pet.PetKind
import ai.antigem.ui.settings.SettingsSection.*
import ai.antigem.ui.settings.navigation.SettingsAvailability
import ai.antigem.ui.settings.navigation.SettingsLaunch
import ai.antigem.ui.settings.navigation.SettingsRoute
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Compatibility adapter for the current chat-owned presentation. Only this boundary and its
 * feature bindings translate ChatViewModel into the legacy pages' inputs. Remove each branch
 * as its feature migrates. The host itself has no dependency on chat or an agent backend.
 */
@Composable
internal fun ChatSettingsContent(
    vm: ChatViewModel,
    windowVisible: Boolean,
    launch: SettingsLaunch?,
    agyStatus: AgentStatusEntry?,
    localInstalled: Boolean?,
    useSshTerminal: Boolean,
    chatFontScale: Float,
    onInstallLocalTools: () -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenNetworkInspector: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val home = rememberLazyListState()
    val pets = rememberLazyListState()
    val claude = remember(vm) {
        ClaudeSettingsDeps(vm.claudeAccount, vm.claudeConfig, vm.claudeBackend, vm.claudePrefs)
    }
    // This VM constructs all four backend bindings. Enabled membership controls access.
    val access = SettingsAvailability(
        agents = vm.enabledAgents.homeValue(),
        developer = DeveloperOptions.enabled,
        remote = AuthPreferences.currentRemoteMode,
        localInstalled = localInstalled,
        jarvisEnabled = JarvisPreferences.enabled.state.homeValue(),
        voiceAssistant = JarvisPreferences.voiceAssistant.state.homeValue()
    )
    val servers = vm.mcpServers.homeValue()
    val names = if (LocalSettingsReady.current) remember(servers) { servers.map { it.name } } else emptyList()
    SettingsScreen(launch, access, names, windowVisible, onDismiss) { route, nav ->
        val bg = AppColors.card
        val border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
        val section = route.section
        val rea = { nav.open(REA) }
        val groups = { nav.open(REA_GROUPS) }
        val adb = { nav.open(ADB_CONNECT) }
        val plugins = { nav.open(WEBVIEW_EXTENSIONS) }
        when (if (section.requiresTermuxNotice()) TERMUX_ONLY else section) {
            TERMUX_ONLY -> ai.antigem.ui.settings.chroot.TermuxOnlyNotice(
                section.title, bg, border, note = if (section == BACKUPS) L.settings.dialog.theUbuntuChrootHasItsOwn else null
            ) { nav.open(SERVERS) }
            MAIN -> MainSettingsMenu(
                isServerOnline = vm.isServerOnline.homeValue() == true,
                isBridgeOnline = vm.isBridgeOnline.homeValue() == true,
                useSshTerminal = useSshTerminal,
                mcpServers = servers,
                isFloatingDiagnosticsEnabled = vm.isFloatingDiagnosticsEnabled.homeValue(),
                isLocalToolsInstalled = localInstalled == true,
                cardBg = bg,
                scrollState = home,
                enabledAgents = access.agents,
                claude = claude,
                openCode = vm.openCodeBackend,
                codex = vm.codexBackend,
                dsh = vm.dshBackend,
                onSearch = nav::openSearch,
                onNavigate = nav::open
            )
            LANGUAGE -> LanguageScreen { nav.open(SettingsRoute.LanguageTexts(it)) }
            LANGUAGE_TEXTS -> LanguageTextsScreen((route as SettingsRoute.LanguageTexts).id) {
                nav.open(SettingsRoute.LanguageTexts(it))
            }
            PETS -> PetsSettingsScreen(
                onEditPet = { nav.open(SettingsRoute.Pet(it.id)) },
                onEditPack = { nav.open(SettingsRoute.Pet("pack:$it")) },
                onCloseSettings = nav::done,
                onOpenStore = { nav.open(PET_STORE) },
                listState = pets
            )
            PET_STORE -> PetStoreScreen()
            PET_EDIT -> {
                val id = (route as SettingsRoute.Pet).id
                if (id.startsWith("pack:")) {
                    PackEditScreen(id.removePrefix("pack:"), onGone = { nav.open(PETS) })
                } else PetEditScreen(PetKind.of(id))
            }
            THEMES -> ThemesSubScreen(vm.themeMode.collectAsState().value, bg, vm::setThemeMode)
            APPEARANCE -> AppearanceSubScreen(
                chatFontScale = chatFontScale,
                cardBg = bg,
                cardBorder = border,
                onSetChatFontScale = vm::setChatFontScale,
                onApplyAppFontScale = { scale ->
                    vm.setAppFontScale(scale)
                    AppFontScale.restart(context)
                },
                onOpenFloatingPills = { nav.open(FLOATING_PILLS) },
                chatHeaderItems = vm.chatHeaderItems.collectAsState().value,
                onSetChatHeaderItems = vm::setChatHeaderItems,
                groupAgentSteps = vm.groupAgentSteps.collectAsState().value,
                onToggleGroupAgentSteps = vm::setGroupAgentSteps,
                groupStepsMin = vm.groupStepsMin.collectAsState().value,
                onSetGroupStepsMin = vm::setGroupStepsMin,
                showMessageStats = vm.showMessageStats.collectAsState().value,
                onToggleShowMessageStats = vm::setShowMessageStats
            )
            FLOATING_PILLS -> FloatingPillsSubScreen(
                floatingSwitcherOrientation = vm.floatingSwitcherOrientation.collectAsState().value,
                floatingSwitcherItems = vm.floatingSwitcherItems.collectAsState().value,
                floatingSwitcherAutoCollapseSec = vm.floatingSwitcherAutoCollapseSec.collectAsState().value,
                floatingSwitcherHandleIcon = vm.floatingSwitcherHandleIcon.collectAsState().value,
                cardBg = bg,
                cardBorder = border,
                onSetFloatingSwitcherOrientation = vm::setFloatingSwitcherOrientation,
                onSetFloatingSwitcherHandleIcon = vm::setFloatingSwitcherHandleIcon,
                onSetFloatingSwitcherItems = vm::setFloatingSwitcherItems,
                onSetFloatingSwitcherAutoCollapseSec = vm::setFloatingSwitcherAutoCollapseSec,
                onResetFloatingSwitcherPosition = vm::resetFloatingSwitcherPosition
            )
            SERVERS -> LegacyServersPage(vm, nav, bg, border, onInstallLocalTools)
            UBUNTU_CHROOT -> ai.antigem.ui.settings.chroot.ChrootManageScreen(
                path = (route as SettingsRoute.Ubuntu).path,
                cardBg = bg,
                cardBorder = border,
                onOpenTerminal = {
                    onOpenTerminal()
                    nav.done()
                },
                onDeleted = { nav.open(SERVERS) }
            )
            CONNECT_PC -> ai.antigem.ui.pc.ConnectPcScreen(cardBg = bg, cardBorder = border)
            WEBVIEW_EXTENSIONS -> WebViewExtensionsScreen(onChanged = { vm.refreshMcpServers() })
            SLASH_COMMANDS -> CustomSlashCommandsScreen()
            LOCAL -> ai.antigem.ui.local.LocalAgentSettingsScreen()
            PROJECT_CHECKPOINTS -> ai.antigem.ui.checkpoint.ProjectCheckpointsScreen()
            MCP -> LegacyMcpPage(vm, nav, bg, border)
            SKILLS_PLUGINS -> LegacySkillsPage(vm, bg, border)
            TERMINAL -> LegacyTerminalPage(vm, bg, border, onOpenTerminal) { nav.open(SERVERS) }
            BACKUPS -> BackupsSubScreen(
                isServerOnline = vm.isServerOnline.collectAsState().value == true,
                isBridgeOnline = vm.isBridgeOnline.collectAsState().value == true,
                cardBg = bg,
                cardBorder = border,
                onStopServer = { LocalServerManager.stopServer() }
            )
            DATA_PROTECTION -> DataProtectionSubScreen(cardBg = bg, cardBorder = border)
            COMMANDS -> LegacyCommandsPage(vm, bg, border, active = nav.current == route && launch != null)
            DIAGNOSTICS -> DiagnosticsSubScreen(
                isFloatingDiagnosticsEnabled = vm.isFloatingDiagnosticsEnabled.collectAsState().value,
                onToggleFloatingDiagnostics = vm::setFloatingDiagnosticsEnabled,
                isNetworkInspectorEnabled = vm.isNetworkInspectorEnabled.collectAsState().value,
                onToggleNetworkInspector = vm::setNetworkInspectorEnabled,
                isFloatingNetworkInspectorEnabled = vm.isFloatingNetworkInspectorEnabled.collectAsState().value,
                onToggleFloatingNetworkInspector = vm::setFloatingNetworkInspectorEnabled,
                onOpenNetworkInspector = onOpenNetworkInspector,
                cardBg = bg,
                cardBorder = border
            )
            AGENTS -> ai.antigem.ui.agents.AgentsSettingsPage(
                enabled = access.agents,
                isApplying = vm.isApplyingAgents.collectAsState().value,
                onApply = vm::applyAgents,
                onOpenGlobalContext = { nav.open(GLOBAL_CONTEXT) },
                onOpenAgentMemory = { nav.open(AGENT_MEMORY) },
                onOpenQueue = { nav.open(MESSAGE_QUEUE) },
                onOpenEgm = { nav.open(EGM) }
            )
            GLOBAL_CONTEXT -> GlobalContextScreen()
            EGM -> EgmScreen(bg, border)
            MESSAGE_QUEUE -> ai.antigem.ui.agents.MessageQueueSettings()
            AGENT_MEMORY -> AgentMemoryScreen(onOpenHistory = { nav.open(AGENT_HISTORY) })
            AGENT_HISTORY -> AgentHistoryScreen()
            STEM_RENDERING -> StemRenderingScreen()
            TEAMS -> ai.antigem.ui.teams.TeamsSettingsContent(vm, Modifier.fillMaxSize()) {
                ai.antigem.ui.teams.TeamsNav.open()
                nav.done()
            }
            JARVIS -> ai.antigem.ui.jarvis.JarvisSettingsScreen(bg, border) { page ->
                nav.open(SettingsSection.entries.first { it.jarvisPage == page })
            }
            JARVIS_AGENT, JARVIS_PERSONALITY, JARVIS_SETUP, JARVIS_WAKE, JARVIS_LISTEN,
            JARVIS_VOICE, JARVIS_TASKS, JARVIS_APPROVALS, JARVIS_SCREEN, JARVIS_CHAT ->
                ai.antigem.ui.jarvis.JarvisSettingsSectionPage(section.jarvisPage!!, bg, border)
            ANTIGRAVITY -> AntigravitySettingsMenu(
                mcpServers = servers,
                allSkills = vm.allSkills.collectAsState().value,
                installedPlugins = vm.installedPlugins.collectAsState().value,
                commandAutoExecutionPolicy = vm.commandAutoExecutionPolicy.collectAsState(initial = "CASCADE_COMMANDS_AUTO_EXECUTION_EAGER").value,
                cardBg = bg,
                onNavigate = nav::open
            )
            AGY_CLI -> LegacyCardColumn {
                ai.antigem.ui.agents.AgyCliCard()
                val auth = vm.agyAuthInfo.collectAsState().value
                ai.antigem.ui.agents.AgyAccountCard(agyStatus, auth, { vm.logoutFromAgyHub() }, { vm.cancelAgyLogin() })
                ai.antigem.ui.agents.AgyAccountsCard(agyStatus, auth)
                ai.antigem.ui.agents.AgyHubConnectionCard()
                ai.antigem.ui.agents.AgyTelemetryCard()
                ai.antigem.ui.agents.AgyBrowserAccessCard()
                ai.antigem.ui.agents.AgyUninstallCard()
            }
            AGY_CLOUD -> LegacyCardColumn { ai.antigem.ui.cloud.AgyCloudSettingsCard() }
            AGY_VOICE -> LegacyCardColumn { ai.antigem.ui.voice.AgyVoiceCallSettingsCard() }
            HOME_SCREEN -> LegacyCardColumn { ai.antigem.ui.homescreen.HomeScreenSettingsCard() }
            FILE_PICKER -> LegacyCardColumn { ai.antigem.ui.files.FilePickerSettingsCard() }
            CLAUDE -> ai.antigem.ui.claude.ClaudeSettingsGroup(claude, bg) { nav.open(SettingsRoute.Claude(it)) }
            OPENCODE -> ai.antigem.ui.opencode.OpenCodeSettingsGroup(vm.openCodeBackend, bg) { nav.open(SettingsRoute.OpenCode(it)) }
            CODEX -> ai.antigem.ui.codex.CodexSettingsGroup(vm.codexBackend, bg) { nav.open(SettingsRoute.Codex(it)) }
            DSH -> ai.antigem.ui.dsh.DshSettingsGroup(vm.dshBackend, bg) { nav.open(SettingsRoute.Dsh(it)) }
            CLAUDE_PAGE -> ai.antigem.ui.claude.ClaudeSettingsScreen(claude, (route as SettingsRoute.Claude).page, rea, groups)
            OPENCODE_PAGE -> ai.antigem.ui.opencode.OpenCodeSettingsScreen(vm.openCodeBackend, (route as SettingsRoute.OpenCode).page, rea, groups)
            CODEX_PAGE -> ai.antigem.ui.codex.CodexSettingsScreen(vm.codexBackend, (route as SettingsRoute.Codex).page, rea, groups)
            DSH_PAGE -> ai.antigem.ui.dsh.DshSettingsScreen(vm.dshBackend, (route as SettingsRoute.Dsh).page, rea, groups)
            UTILITIES -> Unit // Empty compatibility ID, excluded by SettingsAvailability.
            GITHUB -> GitHubScreen(bg, border) { project ->
                IdeDaemonManager.setActiveProject(project)
                vm.onProjectChanged(project.path)
                nav.done()
            }
            ADB_CONNECT -> AdbConnectScreen(bg, border)
            ANDROID_AUTOMATION -> AndroidAutomationScreen(bg, border, adb)
            NETWORK_INTERCEPTOR -> NetcapSettingsScreen(bg, border)
            TERMUX_SUPPORT -> TermuxSupportMenu(bg, nav::open)
            TERMUX_API -> TermuxApiSubScreen(bg, border)
            X11_DESKTOP -> X11DesktopScreen(bg, border, adb)
            REA -> ReaScreen(bg, border, onOpenGroups = groups, onOpenAdbConnect = adb, onOpenPlugins = plugins)
            ANDROID_DEV -> AndroidDevScreen(bg, border, onOpenAdbConnect = adb, onOpenPlugins = plugins)
            REA_GROUPS -> ReaGroupsScreen(bg, border, onOpenRea = rea)
            ABOUT -> AboutSubScreen(bg, border) { nav.open(CHANGELOG) }
            CHANGELOG -> ChangelogScreen(bg, border)
            UPDATES -> UpdateSettingsScreen(bg, border)
            DEVELOPER -> DeveloperOptionsScreen(
                cardBg = bg,
                cardBorder = border,
                hudOn = vm.isFloatingDiagnosticsEnabled.collectAsState().value,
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

@Composable
private fun LegacyCardColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().bouncyVerticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}
