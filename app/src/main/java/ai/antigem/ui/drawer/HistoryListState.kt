package ai.antigem.ui.drawer

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.focus.FocusRequester
import kotlinx.coroutines.flow.first

/** A search starts at the same place, then keeps its changes separate from the original list. */
@Stable
internal class HistoryListState(
    val list: LazyListState,
    initialFilter: HistoryFilter = HistoryFilter()
) {
    var filter by mutableStateOf(initialFilter)
    var parents by mutableStateOf(emptySet<String>())
    var groups by mutableStateOf(emptySet<String>())
    var query by mutableStateOf("")
    var groupedOverride by mutableStateOf<Boolean?>(null)
    var archiveOverride by mutableStateOf<Boolean?>(null)
    var jump by mutableIntStateOf(0)
    var removed by mutableStateOf<Pair<String, Int>?>(null)
    var focusKey by mutableStateOf<String?>(null)
    var lastTarget by mutableStateOf<String?>(null)

    fun toggleGroup(folder: String) {
        groups = if (folder in groups) groups - folder else groups + folder
    }

    fun toggleParent(id: String) {
        parents = if (id in parents) parents - id else parents + id
    }

    fun search() = HistoryListState(
        LazyListState(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset), filter
    ).also {
        it.parents = parents
        it.groups = groups
    }

    fun changeFilter(value: HistoryFilter) {
        filter = value
        list.requestScrollToItem(0)
    }

    fun changeQuery(value: String) {
        query = value
        list.requestScrollToItem(0)
    }
}

@Composable
internal fun HistoryListEffects(
    active: Boolean,
    searching: Boolean,
    state: HistoryListState,
    tree: HistoryTree,
    rows: List<HistoryRow>,
    currentKey: String?,
    currentParents: List<String>
) {
    val list = state.list
    // Do not chase the active chat on every title, run-state or order refresh.
    val root = currentParents.lastOrNull() ?: currentKey
    val group = remember(tree, root) { root?.let(tree::hiddenGroup) }
    val target = remember(rows, currentKey) { rows.indexOfFirst { it.key == currentKey } }
    val removal = state.removed
    val gone = removal != null && rows.none { it.key == removal.first }
    LaunchedEffect(active, state, currentKey, currentParents, group, state.jump) {
        if (active && !searching && currentKey != null) {
            state.parents += currentParents
            if (group != null) state.groups += group
        }
    }
    LaunchedEffect(active, state, currentKey, target, state.jump) {
        if (!active || searching || gone) return@LaunchedEffect
        if (currentKey == null) {
            if (state.lastTarget != null) list.scrollToItem(0)
            state.lastTarget = null
            state.jump = 0
            return@LaunchedEffect
        }
        if (target < 0 || (state.lastTarget == currentKey && state.jump == 0)) return@LaunchedEffect
        // Give the lazy list the updated groups first. Content padding reserves the two bars.
        withFrameNanos { }
        val info = list.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.key == currentKey }
        if (item == null || item.offset < 0 ||
            item.offset + item.size > info.viewportEndOffset - info.afterContentPadding) {
            list.scrollToItem(target)
        }
        state.lastTarget = currentKey
        state.jump = 0
    }
    LaunchedEffect(active, state, removal, gone) {
        if (!active || !gone || removal == null) return@LaunchedEffect
        val nearest = rows.indices.filter { rows[it] is HistoryRow.Session || rows[it] is HistoryRow.Team }
            .minByOrNull { kotlin.math.abs(it - removal.second) }
        state.removed = null
        if (nearest != null) {
            state.focusKey = rows[nearest].key
            if (list.layoutInfo.visibleItemsInfo.none { it.key == state.focusKey }) list.scrollToItem(nearest)
        }
    }
}

@Composable
internal fun RestoreRowFocus(state: HistoryListState, key: String, focus: FocusRequester) {
    if (state.focusKey == key) {
        LaunchedEffect(key) {
            snapshotFlow { state.list.layoutInfo.visibleItemsInfo.any { it.key == key } }.first { it }
            focus.requestFocus()
            state.focusKey = null
        }
    }
}
