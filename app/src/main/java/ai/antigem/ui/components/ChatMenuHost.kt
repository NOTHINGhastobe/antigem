package ai.antigem.ui.components

import ai.antigem.theme.AppColors
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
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
import androidx.compose.ui.unit.*
import top.yukonga.miuix.kmp.glass.*
import kotlin.math.roundToInt

internal class ChatOverlays {
    var sheets by mutableIntStateOf(0)
    var menu by mutableStateOf<ChatMenuEntry?>(null)
    val focus = FocusRequester()
    var restore: ChatAnchor? = null

    fun onKey(event: KeyEvent): Boolean {
        val entry = menu ?: return false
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
        if (entry.tookFocus) restore = entry.anchor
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
        }
    }
    if (!active && !anchor.handingOff) return focusRequester(anchor.focus)
    val measured = focusRequester(anchor.focus).onGloballyPositioned {
        anchor.bounds = if (it.isAttached) it.boundsInWindow() else Rect.Zero
    }
    if (!LocalChatLive.current) return measured
    val glass = key(anchor) { rememberGlassPopupAnchor() }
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

internal class ChatMenuEntry(
    val anchor: ChatAnchor,
    val dismiss: () -> Unit,
    val visual: @Composable () -> Unit,
    val valueRow: Boolean,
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
    val entry = remember(anchor, maxWidth, maxHeight, horizontalAlignment) {
        ChatMenuEntry(anchor, { dismiss() }, { icon() }, valueRow, maxWidth, maxHeight, horizontalAlignment) {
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
        LaunchedEffect(entry) { if (anchor.bounds.isEmpty) entry.dismiss() }
    } else key(entry) {
        // An in-window touch menu leaves the editor focused. D-pad navigation
        // transfers focus to the panel, so finish IME dismissal first.
        val input = LocalInputModeManager.current
        val keyboard = remember(entry) { input.inputMode == InputMode.Keyboard }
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
        var bounds by remember { mutableStateOf(Rect.Zero) }
        // Consume the first tap even during initial measurement, before the panel is placed.
        Box(Modifier.fillMaxSize().pointerInput(entry) { detectTapGestures { entry.dismiss() } })
        Box(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                .onGloballyPositioned { bounds = it.boundsInWindow() }
                .focusRequester(host.focus).onFocusChanged {
                    entry.hasFocus = it.hasFocus
                    if (it.hasFocus) entry.tookFocus = true
                }
                .focusProperties { onExit = { if (entry.shown) cancelFocusChange() } }.focusGroup()
        ) {
            if (overlayReady(dismissIme = keyboard, onDismissRequest = entry.dismiss) && !bounds.isEmpty) {
                LaunchedEffect(entry) { entry.shown = true }
                val density = LocalDensity.current
                val origin = if (entry.valueRow && !anchor.value.isEmpty) anchor.value else rect
                val space = with(density) { maxOf(bounds.bottom - origin.top, origin.bottom - bounds.top).toDp() }
                val width = with(density) { (bounds.width.toDp() - 16.dp).coerceIn(0.dp, entry.maxWidth) }
                val height = (space - 16.dp).coerceIn(96.dp, entry.maxHeight)
                val compact = with(density) { bounds.width.toDp() < 224.dp || space < 144.dp }
                val glass = if (scene != null && !compact) anchor.glass else null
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
                            cornerRadius = 24.dp, content = body
                        )
                    }
                } else {
                    SolidMenu(entry, origin, bounds, width, height, compact, body)
                }
            }
        }
    }
}

@Composable
private fun BoxScope.SolidMenu(
    entry: ChatMenuEntry,
    origin: Rect,
    bounds: Rect,
    width: Dp,
    height: Dp,
    compact: Boolean,
    content: @Composable ColumnScope.() -> Unit
) {
    BackHandler(entry.shown, entry.dismiss)
    val direction = LocalLayoutDirection.current
    val below = bounds.bottom - origin.top >= origin.bottom - bounds.top
    val pivotX = entry.horizontalAlignment.align(0, 2, direction) / 2f
    val pivot = TransformOrigin(pivotX, if (below) 0f else 1f)
    val shape = RoundedCornerShape(24.dp)
    val density = LocalDensity.current
    val limit = if (compact) with(density) { (bounds.height.toDp() - 16.dp).coerceIn(0.dp, entry.maxHeight) } else height
    AnimatedVisibility(
        visible = entry.shown,
        enter = fadeIn(tween(120)) + scaleIn(tween(160), initialScale = .82f, transformOrigin = pivot),
        exit = fadeOut(tween(100)) + scaleOut(tween(130), targetScale = .82f, transformOrigin = pivot),
        modifier = Modifier.align(Alignment.TopStart).layout { measurable, constraints ->
            val child = measurable.measure(constraints)
            val margin = 8.dp.roundToPx()
            val x = origin.left - bounds.left +
                entry.horizontalAlignment.align(child.width, origin.width.roundToInt(), direction)
            val fitsBelow = child.height + margin <= bounds.bottom - origin.top
            val y = when {
                compact -> bounds.height - child.height - margin
                below || fitsBelow -> origin.top - bounds.top
                else -> origin.bottom - bounds.top - child.height
            }
            layout(constraints.maxWidth, constraints.maxHeight) {
                child.place(
                    x.roundToInt().coerceIn(margin, (bounds.width.toInt() - child.width - margin).coerceAtLeast(margin)),
                    y.roundToInt().coerceIn(margin, (bounds.height.toInt() - child.height - margin).coerceAtLeast(margin))
                )
            }
        }
    ) {
        Column(
            Modifier.width(width).heightIn(max = limit)
                .shadow(8.dp, shape).clip(shape).background(AppColors.card.copy(alpha = 1f))
                .verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
            content = content
        )
    }
}
