package ai.antigem.ui.settings.navigation

import ai.antigem.BuildConfig
import ai.antigem.domain.model.AgentKind
import ai.antigem.ui.donate.Donate
import ai.antigem.ui.settings.SettingsSection

/** Immutable inputs so background indexing and foreground navigation apply the same page gates.
 * The chat adapter supplies only enabled agents with bindings in this window. */
internal data class SettingsAvailability(
    val agents: Set<AgentKind>,
    val developer: Boolean,
    val remote: Boolean,
    val localInstalled: Boolean?,
    val jarvisEnabled: Boolean,
    val voiceAssistant: Boolean,
) {
    fun allows(section: SettingsSection): Boolean = when (section) {
        SettingsSection.CLAUDE, SettingsSection.CLAUDE_PAGE -> AgentKind.CLAUDE in agents
        SettingsSection.OPENCODE, SettingsSection.OPENCODE_PAGE -> AgentKind.OPENCODE in agents
        SettingsSection.CODEX, SettingsSection.CODEX_PAGE -> AgentKind.CODEX in agents
        SettingsSection.DSH, SettingsSection.DSH_PAGE -> AgentKind.DSH in agents
        SettingsSection.LOCAL -> AgentKind.LOCAL in agents
        SettingsSection.ANTIGRAVITY, SettingsSection.AGY_CLI, SettingsSection.AGY_CLOUD,
        SettingsSection.AGY_VOICE, SettingsSection.MCP, SettingsSection.SKILLS_PLUGINS,
        SettingsSection.COMMANDS -> AgentKind.AGY in agents
        SettingsSection.DEVELOPER, SettingsSection.DIAGNOSTICS,
        SettingsSection.DEV_LOGS, SettingsSection.DEV_RUNTIME -> developer
        SettingsSection.DONATE -> Donate.enabled
        SettingsSection.ANDROID_DEV -> BuildConfig.TARGET_ABI != "x86_64"
        SettingsSection.UBUNTU_CHROOT -> BuildConfig.HAS_CHROOT
        SettingsSection.BACKUPS -> !remote && localInstalled == true
        SettingsSection.JARVIS_SETUP -> jarvisEnabled
        SettingsSection.JARVIS_WAKE, SettingsSection.JARVIS_LISTEN, SettingsSection.JARVIS_VOICE -> voiceAssistant
        SettingsSection.UTILITIES, SettingsSection.TERMUX_ONLY -> false
        else -> true
    }
}
