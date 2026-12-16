package ai.antigem.ui.settings.navigation

import ai.antigem.ui.settings.SettingsSection
import ai.antigem.ui.settings.leadsBackTo
import ai.antigem.ui.settings.search.SettingsSearchNav
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** One Settings presentation. The window visit stack will replace the parent fallback in 8.0B. */
internal class SettingsNavigation(
    initial: SettingsRoute,
    searchVisible: MutableState<Boolean>,
    private val allowed: (SettingsSection) -> Boolean,
    private val unavailable: () -> Unit,
    private val dismiss: () -> Unit,
) {
    val search = SettingsSearchNav()
    var current by mutableStateOf(initial)
        private set
    var searchOpen by searchVisible
        private set
    private var searchOrigin: SettingsRoute? = null
    private var result: SettingsRoute? = null
    private var delivered: SettingsLaunch? = null

    var serversUnsaved = false
    private var pendingLeave by mutableStateOf<(() -> Unit)?>(null)
    val confirmingLeave get() = pendingLeave != null

    private fun leave(action: () -> Unit) {
        if (pendingLeave != null) return
        if (current.section == SettingsSection.SERVERS && serversUnsaved) pendingLeave = action
        else action()
    }

    fun keepEditing() {
        pendingLeave = null
    }

    fun discard() {
        val action = pendingLeave ?: return
        pendingLeave = null
        serversUnsaved = false
        action()
    }

    fun done() = leave(dismiss)

    fun open(section: SettingsSection) = open(SettingsRoute.of(section))

    fun open(route: SettingsRoute) {
        if (route == current) return
        if (!allowed(route.section)) return unavailable()
        leave {
            if (allowed(route.section)) {
                search.target = null
                current = route
                val page = result
                if (page != null && !route.section.leadsBackTo(page.section)) clearSearch()
            } else unavailable()
        }
    }

    /** An external request can arrive on top of a result, the search field or a dirty editor. */
    fun receive(request: SettingsLaunch) {
        // The retained Chat pane may become visible again after opening Terminal.
        if (request === delivered) return
        delivered = request
        if (confirmingLeave) return
        val route = request.route
        if (route == null || !allowed(route.section)) return unavailable()
        if (route == current) {
            clearSearch()
            return
        }
        leave {
            if (allowed(route.section)) {
                clearSearch()
                current = route
            } else unavailable()
        }
    }

    fun openSearch() {
        clearSearch()
        searchOrigin = current
        searchOpen = true
    }

    private fun clearSearch() {
        search.target = null
        search.backToResults = false
        searchOrigin = null
        result = null
        searchOpen = false
    }

    fun closeSearch() {
        val origin = searchOrigin
        clearSearch()
        if (origin != null && origin != current) open(origin)
    }

    fun openResult(route: SettingsRoute?, onOpened: () -> Unit) {
        if (route == null || !allowed(route.section)) return unavailable()
        val select = {
            if (allowed(route.section)) {
                if (searchOrigin == null) searchOrigin = current
                current = route
                result = route
                searchOpen = false
                onOpened()
            } else unavailable()
        }
        if (current == route) select() else leave(select)
    }

    fun back() {
        when {
            searchOpen -> closeSearch()
            current == result -> leave {
                result = null
                search.target = null
                search.backToResults = true
                searchOpen = true
            }
            current == SettingsRoute.Home -> done()
            else -> open(current.section.parent)
        }
    }

    /** Drop an invalid active page immediately, including after a change in another window. */
    fun invalidate() {
        if (allowed(current.section)) return
        clearSearch()
        current = SettingsRoute.Home
        unavailable()
    }
}
