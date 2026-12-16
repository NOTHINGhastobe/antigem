package ai.antigem.ui.components

import ai.antigem.theme.AppColors
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.unit.*
import top.yukonga.miuix.kmp.glass.*
import top.yukonga.miuix.kmp.window.LocalWindowComponentFrame
import top.yukonga.miuix.kmp.window.WindowComponentFrame
import kotlin.math.roundToInt

internal class ChatOverlays {
    var windowSize by mutableStateOf(IntSize.Zero)
    var sheets by mutableIntStateOf(0)
    var menu by mutableStateOf<ChatMenuEntry?>(null)
    var dismissSlash by mutableStateOf<(() -> Unit)?>(null)
    var inputHeightPx by mutableIntStateOf(0)
    val focus = FocusRequester()
    var restore: ChatAnchor? = null

    fun onKey(event: KeyEvent): Boolean {
        val entry = menu
        if (entry == null) {
            val dismiss = dismissSlash ?: return false
            if (event.key != Key.Escape) return false
            if (event.type == KeyEventType.KeyDown) dismiss()
            return true
        }
        return when (event.key) {
            Key.Escape -> {
                if (event.type == KeyEventType.KeyDown && entry.shown) (entry.backToParent ?: entry.dismiss).invoke()
                true
            }
            Key.DirectionDown, Key.DirectionUp, Key.Tab -> {
                if (entry.hasFocus) false else {
                    if (event.type == KeyEventType.KeyDown && entry.mounted) focus.requestFocus()
                    true
                }
            }
            else -> false
        }
    }

    fun release(entry: ChatMenuEntry) {
        if (menu !== entry) return
        menu = null
        // A searchable picker hands focus back to the original editor itself.
        if (entry.tookFocus && entry.kind != ChatMenuKind.Models) restore = entry.anchor
    }
}

@Composable
internal fun chatMenuWindowSize(): IntSize {
    val measured = LocalChatOverlays.current?.windowSize ?: IntSize.Zero
    return if (measured == IntSize.Zero) LocalWindowInfo.current.containerSize else measured
}

// Like Eta's TopLayerHost, supply the IME to Miuix in window coordinates.
// GlassPopupSurface also intersects the host with LocalWindowInfo.containerSize.
// Use the same measured window for both calculations, including after rotation.
@Composable
private fun MenuWindow(content: @Composable (Rect) -> Unit) {
    val size = chatMenuWindowSize()
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val platform = LocalWindowInfo.current
    val window = remember(platform, size, density) {
        object : WindowInfo by platform {
            override val containerSize = size
            override val containerDpSize = with(density) { DpSize(size.width.toDp(), size.height.toDp()) }
        }
    }
    val outer = LocalWindowComponentFrame.current
    val safe = WindowInsets.safeDrawing
    val frame = remember(outer, safe) {
        WindowComponentFrame(
            insets = outer?.insets?.union(safe) ?: safe,
            topCornerRadius = outer?.topCornerRadius ?: 0.dp,
            bottomCornerRadius = outer?.bottomCornerRadius ?: 0.dp
        )
    }
    val insets = frame.insets
    val safeArea = Rect(
        insets.getLeft(density, direction).toFloat(), insets.getTop(density).toFloat(),
        (size.width - insets.getRight(density, direction)).toFloat(),
        (size.height - insets.getBottom(density)).toFloat()
    )
    CompositionLocalProvider(LocalWindowInfo provides window, LocalWindowComponentFrame provides frame) {
        content(safeArea)
    }
}

internal class ChatAnchor {
    var glass by mutableStateOf<GlassPopupAnchor?>(null)
    var handingOff by mutableStateOf(false)
    val focus = FocusRequester()
    var attached = false
    var bounds by mutableStateOf(Rect.Zero)
    var value by mutableStateOf(Rect.Zero)
}

@Composable
internal fun rememberChatAnchor(id: Any? = Unit): ChatAnchor {
    return remember(LocalChatKey.current, id) { ChatAnchor() }
}

@Composable
internal fun Modifier.chatAnchor(anchor: ChatAnchor, radius: Dp = 16.dp, valueRow: Boolean = false, active: Boolean = true): Modifier {
    DisposableEffect(anchor) {
        anchor.attached = true
        onDispose {
            anchor.attached = false
            anchor.bounds = Rect.Zero
            anchor.value = Rect.Zero
        }
    }
    if (!active && !anchor.handingOff) return focusRequester(anchor.focus)
    val measured = focusRequester(anchor.focus).onGloballyPositioned {
        anchor.bounds = if (it.isAttached) it.boundsInWindow() else Rect.Zero
    }
    if (!LocalChatLive.current) return measured
    // Discard the library's cached container, icon and rebound coordinates on
    // resize. The logical anchor owns selection, focus and menu lifetime.
    val glass = key(anchor, chatMenuWindowSize()) { rememberGlassPopupAnchor() }
    DisposableEffect(anchor, glass) {
        anchor.glass = glass
        onDispose { anchor.glass = null }
    }
    return if (valueRow) measured.glassPopupAnchorRow(glass)
    else measured.glassPopupAnchor(glass, radius, floating = true)
}

@Composable
internal fun Modifier.chatAnchorContent(anchor: ChatAnchor?): Modifier {
    if (!LocalChatLive.current) return this
    return anchor?.glass?.let { glassPopupAnchorContent(it) } ?: this
}

@Composable
internal fun Modifier.chatAnchorValue(anchor: ChatAnchor): Modifier {
    val measured = onGloballyPositioned { anchor.value = if (it.isAttached) it.boundsInWindow() else Rect.Zero }
    if (!LocalChatLive.current) return measured
    return anchor.glass?.let { measured.glassPopupAnchorValue(it) } ?: measured
}

internal enum class ChatMenuKind(val fixedViewport: Boolean = false) {
    Actions, History, Context, Models(true), Prompts(true)
}

internal class ChatMenuEntry(
    val anchor: ChatAnchor,
    val dismiss: () -> Unit,
    val visual: @Composable () -> Unit,
    val valueRow: Boolean,
    val kind: ChatMenuKind,
    val maxWidth: Dp,
    val maxHeight: Dp,
    val horizontalAlignment: Alignment.Horizontal,
    val content: @Composable ColumnScope.() -> Unit
) {
    var shown by mutableStateOf(false)
    var hasFocus = false
    var tookFocus = false
    var mounted = false
    var accepted = false
    var backToParent: (() -> Unit)? = null
}

internal val LocalMenuEntry = compositionLocalOf<ChatMenuEntry?> { null }

/** Register only open menus. The trigger retains ownership of state, callbacks and lifetime. */
@Composable
internal fun ChatDropdownMenu(
    anchor: ChatAnchor,
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    valueRow: Boolean = false,
    kind: ChatMenuKind = ChatMenuKind.Actions,
    maxWidth: Dp = 320.dp,
    maxHeight: Dp = 480.dp,
    horizontalAlignment: Alignment.Horizontal = Alignment.End,
    visual: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val host = LocalChatOverlays.current
    if (host == null) {
        AppDropdownMenu(expanded, onDismissRequest, modifier = Modifier.sizeIn(maxWidth = maxWidth, maxHeight = maxHeight), content = content)
        return
    }
    val retained = remember(anchor) { mutableStateOf<ChatMenuEntry?>(null) }
    if (!expanded && retained.value == null) return
    val dismiss by rememberUpdatedState(onDismissRequest)
    val icon by rememberUpdatedState(visual)
    val rows by rememberUpdatedState(content)
    val context by rememberUpdatedState(currentCompositionLocalContext)
    // Keep the original height cap for an open picker if a provider refreshes its list.
    val entry = remember(anchor, valueRow, kind, maxWidth, if (kind.fixedViewport) null else maxHeight, horizontalAlignment) {
        ChatMenuEntry(anchor, { dismiss() }, { icon() }, valueRow, kind, maxWidth, maxHeight, horizontalAlignment) {
            CompositionLocalProvider(context) {
                CompositionLocalProvider(LocalMenuEntry provides host.menu) { rows() }
            }
        }
    }
    DisposableEffect(entry) {
        anchor.handingOff = true
        retained.value = entry
        host.menu?.takeIf { it !== entry }?.dismiss()
        host.menu = entry
        onDispose {
            anchor.handingOff = false
            if (host.menu === entry) host.menu = null
        }
    }
    LaunchedEffect(expanded, entry) {
        if (!expanded) {
            entry.shown = false
            if (!entry.mounted) host.release(entry)
        }
    }
    if (!expanded && host.menu !== entry) SideEffect { retained.value = null }
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
internal fun ChatMenuHost(host: ChatOverlays, scene: ChatBackdrop?) {
    val entry = host.menu
    LaunchedEffect(entry) {
        val target = host.restore
        host.restore = null
        if (entry == null && target != null && target.attached) target.focus.requestFocus()
    }
    if (entry == null) return
    val anchor = entry.anchor
    val rect = anchor.bounds
    if (rect.isEmpty) {
        LaunchedEffect(entry) {
            // During a resize the control may be reattached in the next layout.
            withFrameNanos { }
            if (anchor.bounds.isEmpty) entry.dismiss()
        }
    } else key(entry) {
        // Ordinary D-pad menus take focus after IME dismissal. The full model
        // picker can move focus straight to search with the keyboard still up.
        val input = LocalInputModeManager.current
        val keyboard = remember(entry) { entry.kind != ChatMenuKind.Models && input.inputMode == InputMode.Keyboard }
        val body: @Composable ColumnScope.() -> Unit = {
            DisposableEffect(entry) {
                entry.mounted = true
                onDispose {
                    entry.mounted = false
                    if (!entry.shown) host.release(entry)
                }
            }
            LaunchedEffect(entry) { if (keyboard) host.focus.requestFocus() }
            entry.content(this)
        }
        var hostBounds by remember { mutableStateOf(Rect.Zero) }
        // Consume the first tap even during initial measurement, before the panel is placed.
        Box(Modifier.fillMaxSize().pointerInput(entry) { detectTapGestures { entry.dismiss() } })
        Box(
            Modifier.fillMaxSize()
                .onGloballyPositioned { hostBounds = it.boundsInWindow() }
                .focusRequester(host.focus).onFocusChanged {
                    entry.hasFocus = it.hasFocus
                    if (it.hasFocus) entry.tookFocus = true
                }
                .focusProperties { onExit = { if (entry.shown) cancelFocusChange() } }.focusGroup()
        ) {
            MenuWindow { safeArea ->
                val bounds = hostBounds.intersect(safeArea)
                if (overlayReady(dismissIme = keyboard && entry.kind == ChatMenuKind.Actions, onDismissRequest = entry.dismiss) && !bounds.isEmpty) {
                    LaunchedEffect(entry) { entry.shown = true }
                    val density = LocalDensity.current
                    val origin = if (entry.valueRow && !anchor.value.isEmpty) anchor.value else rect
                    val space = with(density) {
                        val room = if (entry.kind == ChatMenuKind.History)
                            maxOf(bounds.bottom - origin.bottom, origin.top - bounds.top)
                        else maxOf(bounds.bottom - origin.top, origin.bottom - bounds.top)
                        room.coerceIn(0f, bounds.height).toDp()
                    }
                    val viewport = if (entry.kind.fixedViewport) with(density) {
                        pickerMenuSize(bounds.width.toDp(), bounds.height.toDp(), space)
                    } else null
                    val width = viewport?.width ?: with(density) { (bounds.width.toDp() - 16.dp).coerceIn(0.dp, entry.maxWidth) }
                    val height = when {
                        viewport != null -> viewport.height.coerceAtMost(entry.maxHeight)
                        entry.kind == ChatMenuKind.History -> {
                            // Leave the entire pressed row visible unless neither side can fit one action.
                            val room = if (space >= 76.dp) space else with(density) { bounds.height.toDp() }
                            (room - 16.dp).coerceIn(0.dp, entry.maxHeight)
                        }
                        else -> (space - 16.dp).coerceIn(96.dp, entry.maxHeight)
                    }
                    val compact = viewport == null && with(density) { bounds.width.toDp() < 224.dp || space < 144.dp }
                    // GlassPopupColumn probes intrinsic width and height and scrolls its rows.
                    // A single fixed-size child absorbs those probes before they reach LazyColumn.
                    val panel: @Composable ColumnScope.() -> Unit = if (viewport == null) body else {
                        { Column(Modifier.size(width, height), content = body) }
                    }
                    val glass = if (entry.kind != ChatMenuKind.History && scene != null && !compact) anchor.glass else null
                    if (scene != null && glass != null) {
                        val sizing = GlassPopupSizing(width, width, height, 8.dp)
                        if (entry.valueRow) {
                            GlassDropdownPopup(
                                show = entry.shown, onDismissRequest = entry.dismiss, anchorBounds = rect,
                                anchor = glass, backdrop = scene, sizing = sizing, cornerRadius = 24.dp,
                                content = body
                            )
                        } else {
                            GlassTransformPopup(
                                show = entry.shown, onDismissRequest = entry.dismiss, anchor = glass,
                                backdrop = scene, anchorContent = entry.visual, sizing = sizing,
                                horizontalAlignment = entry.horizontalAlignment,
                                contentPadding = PaddingValues(vertical = if (viewport == null) GlassPopupDefaults.ContentPaddingVertical else 0.dp),
                                cornerRadius = 24.dp, content = panel
                            )
                        }
                    } else {
                        SolidMenu(entry, origin, hostBounds, bounds, width, height, compact, panel)
                    }
                }
            }
        }
    }
}

/** The available height already excludes the IME, bars, cutouts and any space outside the host. */
internal fun pickerMenuSize(width: Dp, height: Dp, anchorSpace: Dp): DpSize = DpSize(
    width = minOf(480.dp, width * .9f, width - 16.dp).coerceAtLeast(0.dp),
    height = minOf(620.dp, height * .75f, anchorSpace - 16.dp).coerceAtLeast(0.dp)
)

/** Miuix 0.9.5-rc06 GlassPopupSurface placement, in window pixels. Keep
 * the same anchor edge even when the panel must scroll in a short window. */
internal fun chatMenuPanel(
    origin: Rect,
    bounds: Rect,
    size: IntSize,
    margin: Float,
    alignment: Alignment.Horizontal,
    direction: LayoutDirection,
    besideRow: Boolean = false
): Rect {
    val leftLimit = bounds.left + margin
    val left = (origin.left + alignment.align(size.width, origin.width.roundToInt(), direction))
        .coerceIn(leftLimit, (bounds.right - size.width - margin).coerceAtLeast(leftLimit))
    val topLimit = minOf(bounds.top + margin, origin.top).coerceAtLeast(bounds.top)
    val startBelow = if (besideRow) origin.bottom + margin else origin.top
    val endAbove = if (besideRow) origin.top - margin else origin.bottom
    val below = bounds.bottom - margin - startBelow
    val above = endAbove - topLimit
    val target = if (size.height <= below || below >= above) startBelow else endAbove - size.height
    val top = target.coerceIn(topLimit, (bounds.bottom - size.height - margin).coerceAtLeast(topLimit))
    return Rect(left, top, left + size.width, top + size.height)
}

@Composable
private fun BoxScope.SolidMenu(
    entry: ChatMenuEntry,
    origin: Rect,
    hostBounds: Rect,
    bounds: Rect,
    width: Dp,
    height: Dp,
    compact: Boolean,
    content: @Composable ColumnScope.() -> Unit
) {
    BackHandler(entry.shown, entry.dismiss)
    val direction = LocalLayoutDirection.current
    val shape = RoundedCornerShape(24.dp)
    val limit = if (compact && entry.kind != ChatMenuKind.History) with(LocalDensity.current) {
        (bounds.height.toDp() - 16.dp).coerceIn(0.dp, entry.maxHeight)
    } else height
    AnimatedVisibility(
        visible = entry.shown,
        enter = EnterTransition.None,
        exit = ExitTransition.None,
        modifier = Modifier.align(Alignment.TopStart)
    ) {
        val scale = transition.animateFloat(
            transitionSpec = { tween(if (targetState == EnterExitState.Visible) 160 else 130) },
            label = "Menu scale"
        ) { if (it == EnterExitState.Visible) 1f else .82f }
        val opacity = transition.animateFloat(
            transitionSpec = { tween(if (targetState == EnterExitState.Visible) 120 else 100) },
            label = "Menu opacity"
        ) { if (it == EnterExitState.Visible) 1f else 0f }
        Column(
            Modifier.layout { measurable, constraints ->
                val child = measurable.measure(constraints)
                val panel = chatMenuPanel(origin, bounds, IntSize(child.width, child.height),
                    8.dp.toPx(), entry.horizontalAlignment, direction, besideRow = entry.kind == ChatMenuKind.History)
                // The visible button can be well inside a clamped panel, especially
                // beside a landscape cutout. Scale from its actual position.
                val pivot = TransformOrigin(
                    ((origin.center.x - panel.left) / child.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                    ((origin.center.y - panel.top) / child.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                )
                layout(constraints.maxWidth, constraints.maxHeight) {
                    child.placeWithLayer(
                        (panel.left - hostBounds.left).roundToInt(),
                        (panel.top - hostBounds.top).roundToInt()
                    ) {
                        transformOrigin = pivot
                        scaleX = scale.value
                        scaleY = scale.value
                        alpha = opacity.value
                    }
                }
            }.width(width).heightIn(max = limit)
                .shadow(8.dp, shape).clip(shape).background(AppColors.card.copy(alpha = 1f))
                .then(if (entry.kind.fixedViewport) Modifier else Modifier.verticalScroll(rememberScrollState()).padding(vertical = 8.dp)),
            content = content
        )
    }
}
