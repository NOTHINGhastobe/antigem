package ai.antigem.ui.settings.navigation

import ai.antigem.ui.navigation.restoreRoute
import ai.antigem.ui.navigation.saveRoute
import ai.antigem.ui.settings.SettingsSection
import ai.antigem.ui.settings.search.SettingsSearchNav
import android.os.Bundle
import androidx.compose.runtime.*

internal data class SettingsVisit(val id: Long, val route: SettingsRoute)

/** The first page is the entry boundary, even when opened directly at an agent subpage.
 * A result marks one edge in this history. Links below it may cross section hierarchies. */
internal class SettingsNavigation(
    initial: SettingsRoute,
    searchVisible: MutableState<Boolean>,
    private val allowed: (SettingsSection) -> Boolean,
    private val unavailable: () -> Unit,
    private val dismiss: () -> Unit,
) {
    val search = SettingsSearchNav()
    private val pages = mutableStateListOf(SettingsVisit(1, initial))
    private var next = 2L
    val visit get() = pages.last()
    val current get() = visit.route
    val atRoot get() = pages.size == 1
    var searchOpen by searchVisible
        private set
    private var resultId: Long? = null
    private var delivered: SettingsLaunch? = null
    private var pendingLeave by mutableStateOf<(() -> Unit)?>(null)
    val confirmingLeave get() = pendingLeave != null
    var serversUnsaved = false

    fun contains(id: Long) = pages.any { it.id == id }

    private fun leave(action: () -> Unit) {
        if (confirmingLeave) return
        if (current.section == SettingsSection.SERVERS && serversUnsaved) {
            val id = visit.id
            pendingLeave = { if (visit.id == id) action() }
        } else action()
    }

    fun keepEditing() { pendingLeave = null }

    fun discard() {
        val action = pendingLeave ?: return
        pendingLeave = null
        action()
    }

    fun done() = leave(dismiss)

    fun open(section: SettingsSection) = open(SettingsRoute.of(section))

    fun open(route: SettingsRoute) {
        if (current == route) return
        navigate(route) {
            // A setup page may link back to its waiting caller. Do not grow a loop.
            val previous = pages.indexOfLast { it.route == route }
            val result = pages.indexOfFirst { it.id == resultId }
            if (previous >= 0 && previous >= result) {
                while (pages.lastIndex > previous) pages.removeAt(pages.lastIndex)
            } else pages.add(SettingsVisit(next++, route))
        }
    }

    private fun navigate(route: SettingsRoute, action: () -> Unit) {
        if (!allowed(route.section)) return unavailable()
        leave {
            if (!allowed(route.section)) unavailable()
            else {
                serversUnsaved = false
                search.target = null
                action()
            }
        }
    }

    fun receive(request: SettingsLaunch) {
        if (request === delivered) return
        delivered = request
        if (confirmingLeave) return
        val route = request.route
        if (route == null || !allowed(route.section)) return unavailable()
        if (route == current) {
            if (searchOpen) closeSearch()
            return
        }
        navigate(route) {
            closeSearch()
            pages.add(SettingsVisit(next++, route))
        }
    }

    fun openSearch() {
        search.target = null
        search.backToResults = false
        resultId = null
        searchOpen = true
    }

    fun closeSearch() {
        search.backToResults = false
        searchOpen = false
    }

    fun openResult(route: SettingsRoute?, onOpened: () -> Unit) {
        if (route == null || !allowed(route.section)) return unavailable()
        navigate(route) {
            val page = SettingsVisit(next++, route)
            pages.add(page)
            resultId = page.id
            searchOpen = false
            onOpened()
        }
    }

    fun back() {
        when {
            confirmingLeave -> keepEditing()
            searchOpen -> closeSearch()
            atRoot -> done()
            else -> leave {
                serversUnsaved = false
                val removed = pages.removeAt(pages.lastIndex)
                search.target = null
                if (removed.id == resultId) {
                    resultId = null
                    search.backToResults = true
                    searchOpen = true
                }
                invalidate()
            }
        }
    }

    fun invalidate() {
        if (allowed(current.section)) return
        keepEditing()
        search.target = null
        while (pages.size > 1 && !allowed(current.section)) pages.removeAt(pages.lastIndex)
        if (!allowed(current.section)) pages[0] = SettingsVisit(next++, SettingsRoute.Home)
        if (pages.none { it.id == resultId }) resultId = null
        unavailable()
    }

    fun save(): Bundle = Bundle().apply {
        putLong("next", next)
        putLong("result", resultId ?: -1)
        putLongArray("ids", pages.map { it.id }.toLongArray())
        for (page in pages) putBundle(page.id.toString(), page.route.saveRoute())
    }

    fun restore(snapshot: Bundle, launch: SettingsLaunch?) {
        val ids = snapshot.getLongArray("ids") ?: return
        val recovered = ids.asList().mapNotNull { id ->
            snapshot.getBundle(id.toString())?.restoreRoute()?.let { SettingsVisit(id, it) }
        }
        if (recovered.isEmpty()) return
        pages.clear()
        pages.addAll(recovered)
        next = snapshot.getLong("next")
        resultId = snapshot.getLong("result").takeIf { contains(it) }
        delivered = launch
    }
}
