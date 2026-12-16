// Adapted from Mangi-11/Eta 0fbbd4b, AgentChatBody.kt and AdaptivePageLayout.kt,
// 2026-12-15, GPL-3.0. The selection overlay stays in the clear part of the pane.
package ai.antigem.ui.chat

import android.os.Build
import android.view.RoundedCorner
import ai.antigem.ui.components.LocalChatPage
import ai.antigem.ui.components.capturePage
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Eta's floating bottom allowance, including the 10 dp already inside ChatInputBar.
// Read at measurement time so the IME, gesture bar and curved screen never stack.
@Composable
private fun composerInsets(): WindowInsets {
    val view = LocalView.current
    val safe = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)
    return remember(view, safe) {
        object : WindowInsets by safe {
            override fun getBottom(density: Density): Int = with(density) {
                val radius = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val root = view.rootWindowInsets
                    maxOf(
                        root?.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius ?: 0,
                        root?.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)?.radius ?: 0
                    )
                } else 0
                val lift = (radius * .42f).roundToInt().coerceIn(12.dp.roundToPx(), 26.dp.roundToPx())
                maxOf(safe.getBottom(density), lift - 10.dp.roundToPx())
            }
        }
    }
}

private class LastViewport(var height: Dp)

/** The list alone reaches behind both bars. Selection, suggestions and prompt
 * navigation use the unobscured viewport and share its coordinate origin. */
@Immutable
internal class ChatViewport(private val top: Dp, private val bottom: Dp, private val side: Dp) {
    val contentPadding = PaddingValues(start = side, end = side, top = top + 10.dp, bottom = bottom + 14.dp)

    @Composable
    fun listModifier(): Modifier = Modifier.layout { measurable, constraints ->
        val before = top.roundToPx()
        val height = constraints.maxHeight
        val child = measurable.measure(Constraints.fixed(constraints.maxWidth, height + before + bottom.roundToPx()))
        layout(child.width, height) { child.place(0, -before) }
    }.capturePage(LocalChatPage.current)

    @Composable
    fun emptyPageModifier(): Modifier = Modifier.fillMaxSize().then(listModifier()).padding(top = top, bottom = bottom)
}

@Composable
internal fun ChatFrame(
    expanded: Boolean,
    listState: LazyListState,
    header: @Composable () -> Unit,
    footer: @Composable ColumnScope.() -> Unit,
    suggestions: @Composable BoxScope.() -> Unit,
    body: @Composable BoxScope.(ChatViewport) -> Unit
) {
    val surface = MaterialTheme.colorScheme.surface
    val fade = remember(surface) {
        Brush.verticalGradient(
            0f to Color.Transparent, .26f to surface.copy(alpha = .86f),
            .55f to surface.copy(alpha = .98f), 1f to surface
        )
    }
    // safeDrawing takes the larger of the keyboard and navigation bar insets.
    val horizontal = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
    var headerHeight by remember { mutableIntStateOf(0) }
    Scaffold(
        modifier = Modifier.windowInsetsPadding(composerInsets()),
        containerColor = surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { Box(Modifier.onSizeChanged { headerHeight = it.height }) { header() } },
        bottomBar = {
            Box(
                Modifier.fillMaxWidth().background(fade)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .windowInsetsPadding(horizontal),
                contentAlignment = Alignment.BottomCenter
            ) {
                // Reserve room for the last lines of the reply. On very short windows
                // prioritize the one-line composer, then shrink the field before actions.
                val bounds = if (expanded) Modifier.fillMaxHeight()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                else Modifier.layout { measurable, constraints ->
                    val cap = (constraints.maxHeight - headerHeight - 56.dp.roundToPx())
                        .coerceAtLeast(144.dp.roundToPx()).coerceAtMost(constraints.maxHeight)
                    val child = measurable.measure(constraints.copy(maxHeight = cap))
                    layout(child.width, child.height) { child.place(0, 0) }
                }
                Column(Modifier.widthIn(max = 820.dp).fillMaxWidth().then(bounds)) {
                    if (expanded) {
                        Box(Modifier.fillMaxWidth().layout { measurable, constraints ->
                            val cap = (constraints.maxHeight - 144.dp.roundToPx()).coerceIn(0, 160.dp.roundToPx())
                            val child = measurable.measure(constraints.copy(maxHeight = cap))
                            layout(child.width, child.height) { child.place(0, 0) }
                        }, content = suggestions)
                    }
                    footer()
                }
            }
        }
    ) { bars ->
        // Do not lay out a zero-height list during expanded editing. Keep the
        // composition (including its selection and keyed list state) mounted.
        BoxWithConstraints(
            Modifier.fillMaxSize().layout { measurable, constraints ->
                if (expanded) {
                    layout(constraints.maxWidth, constraints.maxHeight) {}
                } else {
                    val child = measurable.measure(constraints)
                    layout(child.width, child.height) { child.place(0, 0) }
                }
            }.windowInsetsPadding(horizontal).padding(bars)
        ) {
            val top = bars.calculateTopPadding()
            val bottom = bars.calculateBottomPadding()
            val viewport = remember(top, bottom, maxWidth) {
                ChatViewport(top, bottom, ((maxWidth - 820.dp) / 2).coerceAtLeast(0.dp))
            }
            // Scaffold has measured both bars. Read the previous list layout
            // before measuring the new one, including for non-streaming chats.
            val height = maxHeight
            val previous = remember(listState) { LastViewport(height) }
            if (previous.height != height) {
                val count = listState.layoutInfo.totalItemsCount
                val follow = height < previous.height && count > 0 && !listState.canScrollForward &&
                    !listState.isScrollInProgress && !PromptJumpHold.holds(listState)
                SideEffect {
                    previous.height = height
                    if (follow) listState.requestScrollToItem(count - 1)
                }
            }
            body(viewport)
        }
        if (!expanded) {
            Box(Modifier.fillMaxSize().windowInsetsPadding(horizontal).padding(bars), contentAlignment = Alignment.BottomCenter) {
                Box(Modifier.widthIn(max = 820.dp).fillMaxWidth(), content = suggestions)
            }
        }
    }
}
