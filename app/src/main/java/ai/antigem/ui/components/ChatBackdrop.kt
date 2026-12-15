package ai.antigem.ui.components

import ai.antigem.theme.ModernUi
import ai.antigem.theme.isAppInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.*
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Density
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.blur.*
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.*

/** Each window owns the finished scene. Each scrolling pane owns a separate page. */
internal val LocalChatEdges = staticCompositionLocalOf<ChatEdges> { error("A chat window must own the bar measurements") }
internal val LocalChatLive = compositionLocalOf { false }
internal val LocalChatPage = compositionLocalOf<ChatBackdrop?> { null }
internal val LocalChatScene = compositionLocalOf<ChatBackdrop?> { null }
internal val LocalChatOverlays = staticCompositionLocalOf<ChatOverlays?> { null }
internal val LocalChatKey = compositionLocalOf<String?> { null }

/** A TextureView or WebView may be rendered independently of Compose. A consumer over
 * one of those slots gets the pane color instead of an empty or stale texture. */
internal class ChatBackdrop(
    val source: LayerBackdrop,
    private val surface: Color,
    val nativeSlots: MutableMap<Any, Rect>
) : Backdrop by source {
    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
        downscaleFactor: Float
    ) {
        if (coordinates == null || !coordinates.isAttached || source.backdropCoordinates == null) {
            drawRect(surface)
            return
        }
        if (nativeSlots.isNotEmpty()) {
            val area = coordinates.boundsInWindow()
            if (nativeSlots.values.any { it.overlaps(area) }) {
                drawRect(surface)
                return
            }
        }
        with(source) { drawBackdrop(density, coordinates, layerBlock, downscaleFactor) }
    }
}

@Composable
private fun rememberPane(surface: Color, page: ChatBackdrop? = null): ChatBackdrop {
    val layer = rememberLayerBackdrop(backgroundColor = surface)
    val slots = page?.nativeSlots ?: remember { mutableStateMapOf<Any, Rect>() }
    return remember(layer, surface, page) { ChatBackdrop(layer, surface, slots) }
}

@Composable
internal fun Modifier.nativeChatContent(): Modifier {
    val pane = LocalChatPage.current ?: return this
    val slot = remember { Any() }
    DisposableEffect(pane, slot) { onDispose { pane.nativeSlots.remove(slot) } }
    return onGloballyPositioned { coordinates ->
        val rect = if (coordinates.isAttached) coordinates.boundsInWindow() else Rect.Zero
        if (rect.isEmpty) pane.nativeSlots.remove(slot) else pane.nativeSlots[slot] = rect
    }
}

@Composable
internal fun ChatWindow(
    visible: Boolean,
    pageVisible: Boolean,
    conversation: String,
    agent: ai.antigem.domain.model.AgentKind,
    content: @Composable BoxScope.() -> Unit
) {
    val overlays = remember { ChatOverlays() }
    val live = visible && ModernUi.effects && ModernUi.effectsAvailable(LocalView.current)
    val surface = MaterialTheme.colorScheme.surface
    LaunchedEffect(visible) { if (!visible) overlays.menu?.dismiss() }
    val page = if (live && pageVisible) key(conversation) { rememberPane(surface) } else null
    // Unlike an arbitrary draw observer, these consumers have an explicit lifetime. Hold the
    // scene for a short handoff between panels, with no timer while idle or effects are off.
    val demand = overlays.menu != null || overlays.sheets > 0
    val scene = if (live) {
        var retained by remember { mutableStateOf(false) }
        LaunchedEffect(demand) {
            if (!demand && retained) delay(350)
            retained = demand
        }
        if (demand || retained) rememberPane(surface, page) else null
    } else null
    CompositionLocalProvider(
        LocalChatEdges provides remember { ChatEdges() },
        LocalChatOverlays provides overlays,
        LocalChatLive provides live,
        LocalChatKey provides conversation,
        LocalChatPage provides page,
        LocalChatScene provides scene
    ) {
        Box(Modifier.fillMaxSize().background(surface).onPreviewKeyEvent(overlays::onKey)) {
            Box(
                Modifier.fillMaxSize().capturePage(scene).background(surface)
                    .hiddenWhileOffscreen(overlays.menu == null)
            ) {
                ProvideComposerChoices(agent) { content() }
            }
            if (visible) ChatMenuHost(overlays, scene)
        }
    }
}

@Composable
internal fun HistoryPage(
    visible: Boolean,
    state: LazyListState,
    content: @Composable ColumnScope.(ChatEdges) -> Unit
) {
    val surface = MaterialTheme.colorScheme.surfaceVariant
    val scrollable by remember(state) { derivedStateOf { state.canScrollBackward || state.canScrollForward } }
    val page = if (visible && scrollable && LocalChatLive.current) rememberPane(surface) else null
    val edges = remember { ChatEdges() }
    CompositionLocalProvider(LocalChatPage provides page) {
        Column(Modifier.fillMaxSize().padding(start = 10.dp, end = 10.dp, bottom = 6.dp)) {
            content(edges)
        }
    }
}

@Composable
internal fun HistoryBar(
    edges: ChatEdges,
    state: LazyListState,
    bottom: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(if (bottom) edges.measureBottom() else edges.measureTop().zIndex(1f)) {
        ChatBand(state, history = true, bottom = bottom)
        // Include the safe area in the measured header so the first row clears the controls
        // at rest and scrolled rows can pass behind the system icons.
        val inset = if (bottom) Modifier else Modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
            .padding(top = 3.dp)
        Column(Modifier.barBacking(MaterialTheme.colorScheme.surfaceVariant).then(inset), content = content)
    }
}

@Composable
internal fun ChatHeaderBand(state: LazyListState, content: @Composable () -> Unit) {
    Box(LocalChatEdges.current.measureTop()) {
        ChatBand(state)
        Box(Modifier.barBacking(MaterialTheme.colorScheme.surface)) { content() }
    }
}

@Composable
private fun Modifier.barBacking(color: Color) =
    if (LocalChatPage.current != null) this else background(color.copy(alpha = .82f))

private fun Modifier.capturePage(page: ChatBackdrop?): Modifier =
    if (page == null) this else clipToBounds().layerBackdrop(page.source)

/** Keep the feed's parent (selection, jump button and autocomplete) in the unobscured area.
 * The list alone extends into the bars. Its matching content padding preserves scroll offsets. */
@Stable
internal class ChatEdges {
    var top by mutableIntStateOf(0)
        private set
    var bottom by mutableIntStateOf(0)
        private set

    fun measureTop() = Modifier.onSizeChanged { top = it.height }
    fun measureBottom() = Modifier.onSizeChanged { bottom = it.height }

    @Composable
    fun padding(extraTop: Dp = 0.dp, extraBottom: Dp = 0.dp): PaddingValues =
        with(androidx.compose.ui.platform.LocalDensity.current) {
            PaddingValues(top = top.toDp() + extraTop, bottom = bottom.toDp() + extraBottom)
        }

    // A new chat has no LazyColumn to record. Extend the canvas behind the controls,
    // then inset the welcome content so it keeps its original size and position.
    @Composable
    fun emptyPageModifier(): Modifier {
        val canvas = Modifier.fillMaxSize()
        if (LocalChatPage.current == null) return canvas
        return canvas.then(listModifier()).padding(padding())
    }

    @Composable
    fun listModifier(): Modifier {
        val page = LocalChatPage.current
        return Modifier.layout { measurable, constraints ->
            val height = constraints.maxHeight
            val before = top
            val child = measurable.measure(Constraints.fixed(constraints.maxWidth, height + before + bottom))
            layout(child.width, height) { child.place(0, -before) }
        }.capturePage(page)
    }
}

@Composable
private fun BoxScope.ChatBand(state: LazyListState, history: Boolean = false, bottom: Boolean = false) {
    val surface = if (history) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
    val page = LocalChatPage.current
    val gradient = remember(surface, bottom, page != null) {
        val stops = if (page != null) listOf(
            0f to .50f, .25f to .44f, .50f to .32f, .75f to .16f, .90f to .05f, 1f to 0f
        ) else List(17) { index ->
            val t = index / 16f
            t to .90f * (1f - t * t * t * (t * (t * 6f - 15f) + 10f))
        }
        Brush.verticalGradient(*stops.map { (t, a) ->
            (if (bottom) 1f - t else t) to surface.copy(alpha = a)
        }.let { if (bottom) it.reversed() else it }.toTypedArray())
    }
    val effect = if (page == null) Modifier else {
        val tint = remember(surface) { listOf(BlendColorEntry(surface.copy(alpha = .20f))) }
        Modifier.progressiveTextureBlur(
            backdrop = page, shape = RectangleShape, blurRadius = 32f,
            gradient = (if (bottom) ProgressiveBlur.Bottom else ProgressiveBlur.Top).copy(curve = .25f),
            colors = BlurDefaults.blurColors(blendColors = tint)
        )
    }
    Spacer(Modifier.matchParentSize().layout { measurable, constraints ->
        val extra = 20.dp.roundToPx()
        val band = measurable.measure(Constraints.fixed(constraints.maxWidth, constraints.maxHeight + extra))
        layout(band.width, constraints.maxHeight) { band.place(0, if (bottom) -extra else 0) }
    }.graphicsLayer {
        alpha = when {
            !history -> 1f
            bottom && !state.canScrollForward -> 0f
            bottom -> {
                val info = state.layoutInfo
                val last = info.visibleItemsInfo.lastOrNull()
                if (last == null || last.index < info.totalItemsCount - 1) 1f
                else ((last.offset + last.size + info.afterContentPadding - info.viewportEndOffset) /
                    24.dp.toPx()).coerceIn(0f, 1f)
            }
            !state.canScrollBackward -> 0f
            state.firstVisibleItemIndex > 0 -> 1f
            else -> (state.firstVisibleItemScrollOffset / 24.dp.toPx()).coerceIn(0f, 1f)
        }
    }.then(effect).background(gradient))
}

@Composable
internal fun Modifier.livePanel(page: ChatBackdrop, shape: CornerBasedShape, opacity: Float = 1f): Modifier {
    val dark = isAppInDarkTheme()
    val outline = remember(shape) {
        GlassShape(shape.topStart, shape.topEnd, shape.bottomEnd, shape.bottomStart, smoothing = 0f)
    }
    return glassPanel(
        backdrop = page, shape = outline, style = GlassDefaults.style(dark), alpha = opacity,
        material = GlassMaterials.puredThinGlass(dark),
        stroke = GlassEdgeStrokes.forTheme(dark, GlassEdgeStrokes.SmallLight, GlassEdgeStrokes.SmallDark),
        shadow = GlassShadows.Regular, shading = false
    )
}
