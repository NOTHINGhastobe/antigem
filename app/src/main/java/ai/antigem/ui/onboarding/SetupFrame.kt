// Page capture and thin glass adapted from Mangi-11/Eta 0fbbd4b,
// GlassBackdrop.kt and chat/AgentChatInputBar.kt (GPL-3.0).
package ai.antigem.ui.onboarding

import ai.antigem.theme.AppColors
import ai.antigem.theme.ModernUi
import ai.antigem.theme.isAppInDarkTheme
import ai.antigem.ui.components.ChatBackdrop
import ai.antigem.ui.components.capturePage
import ai.antigem.ui.components.livePanel
import ai.antigem.ui.components.rememberPane
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp

/** Soft pools of colour behind the prism. The lower half stays quiet under long forms. */
internal fun Modifier.setupSky(accent: Color, violet: Color, teal: Color) = drawWithCache {
    val span = minOf(size.width, 620.dp.toPx()).coerceAtLeast(1f)
    fun glow(color: Color, x: Float, y: Float, radius: Float) = Brush.radialGradient(
        listOf(color, color.copy(alpha = 0f)),
        center = Offset(size.width * .5f + span * x, span * y), radius = span * radius
    )
    val left = glow(violet.copy(alpha = .16f), -.46f, .14f, .65f)
    val right = glow(teal.copy(alpha = .15f), .48f, .5f, .56f)
    val top = glow(accent.copy(alpha = .17f), .08f, .25f, .56f)
    onDrawBehind {
        drawRect(left)
        drawRect(right)
        drawRect(top)
    }
}

internal val SetupShape = RoundedCornerShape(22.dp)

// Only floating controls may sample the scroll layer. Inline actions are part of
// that layer and draw their tint and reflections directly over the surrounding card.
private val LocalSetupActionPage = compositionLocalOf<ChatBackdrop?> { null }

@Composable
internal fun Modifier.setupGlass(
    radius: Int,
    source: ChatBackdrop? = LocalSetupActionPage.current,
    primary: Boolean = false,
    enabled: Boolean = true
): Modifier {
    val shape = RoundedCornerShape(radius.dp)
    val colors = MaterialTheme.colorScheme
    val dark = isAppInDarkTheme()
    if (!ModernUi.effects || !ModernUi.effectsAvailable(LocalView.current)) {
        val fill = if (primary && enabled) lerp(colors.surfaceContainer, colors.primary, .24f) else colors.surfaceContainer
        return clip(shape).background(fill).border(1.dp, colors.onSurface.copy(alpha = .14f), shape)
    }
    val glass = if (source != null) livePanel(source, shape) else this
    val tint = colors.surfaceContainer.copy(alpha = when {
        source == null -> .38f
        dark -> .55f
        else -> .61f
    })
    val gleam = Color.White.copy(alpha = if (dark) .23f else .86f)
    val edge = colors.onSurface.copy(alpha = if (dark) .09f else .12f)
    val wash = when {
        !enabled -> listOf(Color.Transparent, colors.onSurface.copy(alpha = .04f))
        primary -> listOf(colors.primary.copy(alpha = .40f), colors.primary.copy(alpha = .24f),
            AppColors.accentTeal.copy(alpha = .32f))
        else -> listOf(colors.primary.copy(alpha = .10f), Color.Transparent, AppColors.accentTeal.copy(alpha = .08f))
    }
    return glass.clip(shape).background(tint)
        .background(Brush.linearGradient(wash))
        .background(Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (dark) .11f else .38f),
            .42f to Color.Transparent,
            1f to Color.Transparent
        ))
        .border(1.dp, Brush.linearGradient(listOf(gleam, edge, gleam.copy(alpha = .28f))), shape)
}

@Composable
private fun SetupActions(page: ChatBackdrop?, bottom: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalSetupActionPage provides page) {
        Column(
            Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp), content = bottom
        )
    }
}

/** Only the scrolling body is sampled. Scaffold measures the actions, including wrapped
 * labels, so the last item can always scroll entirely above the floating controls. */
@Composable
internal fun SetupBody(
    modifier: Modifier = Modifier,
    bottom: (@Composable ColumnScope.() -> Unit)? = null,
    centerContent: Boolean = false,
    top: (@Composable (ChatBackdrop?) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val inline = maxHeight < 380.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        val surface = MaterialTheme.colorScheme.surface
        val needsPage = top != null || (!inline && bottom != null)
        val page = if (needsPage && ModernUi.effects && ModernUi.effectsAvailable(LocalView.current)) {
            rememberPane(Color.Transparent)
        } else null

        Scaffold(
            modifier = Modifier.widthIn(max = SetupMaxWidth).fillMaxSize(),
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = { top?.invoke(page) },
            bottomBar = {
                if (!inline && bottom != null) {
                    Box(
                        Modifier.fillMaxWidth().background(
                            Brush.verticalGradient(listOf(surface.copy(alpha = 0f), surface.copy(alpha = .80f)))
                        ).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 14.dp)
                    ) {
                        SetupActions(page, bottom)
                    }
                }
            }
        ) { insets ->
            Column(
                Modifier.fillMaxSize().capturePage(page)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = insets.calculateTopPadding() + 12.dp, bottom = insets.calculateBottomPadding() + 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (centerContent) Arrangement.Center else Arrangement.Top
            ) {
                content()
                if (inline && bottom != null) {
                    Spacer(Modifier.height(20.dp))
                    SetupActions(null, bottom)
                }
            }
        }
    }
}
