// Adapted from Mangi-11/Eta 0fbbd4b, AgentAppRoot.kt (RootOpaqueSlideTransition),
// 2026-12-16, GPL-3.0. Only the foreground moves over AntiGem's open drawer.
package ai.antigem.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt

internal class HistorySettingsSlide(
    val progress: State<Float>,
    val direction: Float,
    val covered: Boolean
)

/** Keep the overlay mounted until it slides out, including a Back during entry. */
@Composable
internal fun historySettingsSlide(open: Boolean): HistorySettingsSlide? {
    val transition = updateTransition(open, label = "History to Settings")
    val progress = transition.animateFloat(
        transitionSpec = { tween(if (targetState) 320 else 280, easing = FastOutSlowInEasing) },
        label = "Settings progress"
    ) { if (it) 1f else 0f }
    if (!open && !transition.currentState && !transition.isRunning) return null
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    return HistorySettingsSlide(progress, direction, open && transition.currentState && !transition.isRunning)
}

@Composable
internal fun ChatSettingsOverlay(visible: Boolean, slide: HistorySettingsSlide?, content: @Composable () -> Unit) {
    if (slide == null) {
        // Other Settings entry points keep their existing transition.
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(320, easing = FastOutSlowInEasing)) +
                fadeIn(animationSpec = tween(250)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(280, easing = FastOutLinearInEasing)) +
                fadeOut(animationSpec = tween(200)),
            modifier = Modifier.fillMaxSize()
        ) { content() }
        return
    }

    // Block touches on the stationary drawer until Settings is completely offscreen.
    Spacer(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } })
    Box(Modifier.fillMaxSize().graphicsLayer {
        translationX = slide.direction * ((1f - slide.progress.value) * size.width).roundToInt()
    }) { content() }
}
