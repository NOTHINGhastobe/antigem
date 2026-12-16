package ai.antigem.ui.drawer

import ai.antigem.data.remote.HostFileUri
import ai.antigem.data.teams.ChatKind
import ai.antigem.data.teams.TeamChat
import ai.antigem.domain.model.AgentKind
import ai.antigem.domain.model.Conversation
import java.util.Calendar

internal sealed interface HistorySource {
    data object All : HistorySource
    data class Agent(val kind: AgentKind) : HistorySource
    data object Jarvis : HistorySource
    data object Teams : HistorySource
}

internal data class HistoryFilter(val source: HistorySource = HistorySource.All, val folder: String? = null) {
    fun includesFolder(key: String) = folder == null || folder == key
}

internal const val PINNED_GROUP = "\u0000pinned"
internal const val NO_FOLDER = "\u0000general"
private const val PREVIEW = 5

/** Resolve folders before filtering. A child without a workspace belongs to its parent's folder.
 * A basename is only a label, never the identity of a project. */
internal class HistoryFolders(chats: List<Conversation>) {
    private val byId = chats.associateBy { it.id }
    private val folders = buildMap<String, String> {
        for (chat in chats) {
            val uri = chat.workspaceUri
            if (uri.isNotBlank()) {
                val key = HostFileUri.folderKey(uri)
                if (key !in this) put(key, HostFileUri.toPath(uri))
            }
        }
    }
    private val names = folders.mapValues { (_, path) -> HostFileUri.name(path).ifBlank { path } }
    private val counts = names.values.groupingBy { it }.eachCount()
    val labels = names.mapValues { (key, name) -> if (counts[name] == 1) name else folders.getValue(key) }

    private val keys = chats.associate { chat ->
        var current = chat
        var hops = 0
        while (current.workspaceUri.isBlank() && hops++ < 32) {
            current = current.parentConversationId?.let(byId::get) ?: break
        }
        chat.id to if (current.workspaceUri.isBlank()) NO_FOLDER else HostFileUri.folderKey(current.workspaceUri)
    }

    fun key(chat: Conversation) = keys[chat.id] ?: NO_FOLDER
    fun path(chat: Conversation) = folders[key(chat)]
    val hasGeneral = NO_FOLDER in keys.values
}

internal fun teamChatPinKey(chatId: String) = "teamchat_$chatId"

internal enum class DateSection { PINNED, TODAY, YESTERDAY, WEEK, MONTH, OLDER }

internal sealed class HistoryRow(val key: String) {
    data object Controls : HistoryRow("history_controls")
    class Date(val section: DateSection) : HistoryRow("sec_${section.name}")
    class Workspace(val folder: String, val count: Int, val expanded: Boolean) : HistoryRow("hdr_$folder") {
        val expandable get() = count > PREVIEW
    }
    class More(val group: Workspace) : HistoryRow("more_${group.folder}") {
        val remaining get() = group.count - PREVIEW
    }
    data object Teams : HistoryRow("hdr_teams_ws")
    data object SideChats : HistoryRow("sec_side_chats")
    class Team(val chat: TeamChat, grouped: Boolean) : HistoryRow(teamRowKey(chat, grouped))
    class Session(val chat: Conversation, val depth: Int, val children: Int, val expanded: Boolean) : HistoryRow(chat.id)
}

internal fun teamRowKey(chat: TeamChat, grouped: Boolean) = when {
    chat.kind == ChatKind.SIDE -> "tc_side_${chat.id}"
    grouped -> "tc_ws_${chat.id}"
    else -> "tc_${chat.id}"
}

/** A single order for rendering, jump-to-current, and restoring focus after removal. */
internal class HistoryTree(
    chats: List<Conversation>,
    private val teams: List<TeamChat>,
    private val sideChats: List<TeamChat>,
    private val pinned: Set<String>,
    folders: HistoryFolders,
    private val grouped: Boolean
) {
    private val byId = chats.associateBy { it.id }
    private val children = chats.groupBy { c -> c.parentConversationId?.takeIf { it != c.id && it in byId } }
    private val roots = children[null].orEmpty().sortedByDescending { it.id in pinned }
    private val groups = if (!grouped) emptyMap() else roots.groupBy {
        if (it.id in pinned) PINNED_GROUP else folders.key(it)
    }
    private val sections = if (grouped) emptyList() else mergedDateSections(roots, teams, pinned)

    fun ancestors(id: String): List<String> {
        val result = linkedSetOf<String>()
        var parent = byId[id]?.parentConversationId
        while (parent != null && parent != id && parent in byId && result.add(parent)) {
            parent = byId[parent]?.parentConversationId
        }
        return result.toList()
    }

    fun hiddenGroup(rootId: String) = groups.entries.firstOrNull { (_, roots) ->
        roots.indexOfFirst { it.id == rootId } >= PREVIEW
    }?.key

    fun rows(expandedParents: Set<String>, expandedGroups: Set<String>): List<HistoryRow> = buildList {
        add(HistoryRow.Controls)
        fun addChat(chat: Conversation, depth: Int = 0) {
            val nested = children[chat.id].orEmpty()
            val expanded = chat.id in expandedParents
            add(HistoryRow.Session(chat, depth, nested.size, expanded))
            if (expanded) nested.forEach { addChat(it, depth + 1) }
        }
        if (!grouped) {
            sections.forEach { (section, entries) ->
                add(HistoryRow.Date(section))
                entries.forEach { entry ->
                    when (entry) {
                        is DrawerDateEntry.TeamChatItem -> add(HistoryRow.Team(entry.chat, false))
                        is DrawerDateEntry.ConvItem -> addChat(entry.conv)
                    }
                }
            }
        } else {
            fun addGroup(key: String, members: List<Conversation>) {
                val group = HistoryRow.Workspace(key, members.size, key in expandedGroups)
                add(group)
                (if (group.expanded) members else members.take(PREVIEW)).forEach { addChat(it) }
                if (group.expandable) add(HistoryRow.More(group))
            }
            groups[PINNED_GROUP]?.let { addGroup(PINNED_GROUP, it) }
            if (teams.isNotEmpty()) {
                add(HistoryRow.Teams)
                teams.forEach { add(HistoryRow.Team(it, true)) }
            }
            groups.forEach { (key, members) -> if (key != PINNED_GROUP) addGroup(key, members) }
        }
        if (sideChats.isNotEmpty()) {
            add(HistoryRow.SideChats)
            sideChats.forEach { add(HistoryRow.Team(it, grouped)) }
        }
    }
}

private sealed interface DrawerDateEntry {
    val updatedAt: Long
    val pinKey: String
    data class ConvItem(val conv: Conversation) : DrawerDateEntry {
        override val updatedAt get() = conv.updatedAt
        override val pinKey get() = conv.id
    }
    data class TeamChatItem(val chat: ai.antigem.data.teams.TeamChat) : DrawerDateEntry {
        override val updatedAt get() = chat.updatedAt
        override val pinKey get() = teamChatPinKey(chat.id)
    }
}

private fun mergedDateSections(
    chats: List<Conversation>,
    teamChats: List<ai.antigem.data.teams.TeamChat>,
    pinnedIds: Set<String>
): List<Pair<DateSection, List<DrawerDateEntry>>> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val today = cal.timeInMillis
    cal.add(Calendar.DAY_OF_YEAR, -1)
    val yesterday = cal.timeInMillis
    cal.add(Calendar.DAY_OF_YEAR, -6)
    val week = cal.timeInMillis
    cal.add(Calendar.DAY_OF_YEAR, -23)
    val month = cal.timeInMillis

    val all = (chats.map { DrawerDateEntry.ConvItem(it) } + teamChats.map { DrawerDateEntry.TeamChatItem(it) })
        .sortedWith(compareByDescending<DrawerDateEntry> { it.pinKey in pinnedIds }.thenByDescending { it.updatedAt })
    val bySection = all.groupBy { e ->
        val t = e.updatedAt
        when {
            e.pinKey in pinnedIds -> DateSection.PINNED
            t >= today -> DateSection.TODAY
            t >= yesterday -> DateSection.YESTERDAY
            t >= week -> DateSection.WEEK
            t >= month -> DateSection.MONTH
            else -> DateSection.OLDER
        }
    }
    return DateSection.entries.mapNotNull { section -> bySection[section]?.let { section to it } }
}

