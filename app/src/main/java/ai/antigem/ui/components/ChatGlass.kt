package ai.antigem.ui.components

import ai.antigem.theme.AppColors
import ai.antigem.theme.ModernUi
import ai.antigem.theme.hasThemeWallpaper
import ai.antigem.theme.isAppInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/**
 * Material positions the sheet inside its outer modifier. A clip or background on that modifier
 * stays at the top of the window and can hide the entire moving sheet, especially short lists.
 * Let the sheet's own surface paint its shape, handle, content and bottom inset together.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatPickerSheet(
    onDismissRequest: () -> Unit,
    // Searchable pickers can shrink while the keyboard is open. Keep their anchors stable.
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    ),
    contentWindowInsets: @Composable () -> WindowInsets = { BottomSheetDefaults.modalWindowInsets },
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = AppColors.card.copy(alpha = 1f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        contentWindowInsets = contentWindowInsets,
        content = content
    )
}

internal enum class ChatSurface { SELECTOR, COMPOSER, FLOATING, MENU }

/**
 * Only the theme surface and its backdrop supply color. Keep the reflection close to the rim,
 * clear of the draft and icons. No activity capture, frame clock or blur of the editing layer.
 */
@Composable
internal fun Modifier.chatGlass(shape: Shape, kind: ChatSurface = ChatSurface.SELECTOR): Modifier {
    val material = ModernUi.material
    val base = AppColors.card
    val ink = MaterialTheme.colorScheme.onSurface
    if (material == ModernUi.Material.SOLID) {
        return clip(shape).background(base.copy(alpha = 1f)).border(1.dp, ink.copy(alpha = .13f), shape)
    }

    val dark = isAppInDarkTheme()
    val liquid = material == ModernUi.Material.LIQUID
    val wallpaper = hasThemeWallpaper()
    val composer = kind == ChatSurface.COMPOSER
    val fill = base.copy(alpha = when {
        // Keep the glass rim and reflection, but never blend chat text into menu labels.
        kind == ChatSurface.MENU -> 1f
        !liquid -> .96f
        // These controls can cover code or selected text while the user moves them.
        kind == ChatSurface.FLOATING -> .94f
        wallpaper -> if (composer) .82f else .76f
        else -> .9f
    })
    // White on white loses the outline. Use a fine neutral keyline and lift in light themes.
    val rim = remember(dark, liquid) {
        val edge = if (dark) Color.White else Color.Black
        Brush.verticalGradient(
            0f to edge.copy(alpha = if (dark && liquid) .34f else .12f),
            .42f to edge.copy(alpha = if (dark) .12f else .095f),
            1f to edge.copy(alpha = if (dark) .18f else .16f)
        )
    }
    val raised = if (dark || !liquid || ModernUi.economical) this else shadow(
        elevation = if (composer) 4.dp else 2.dp,
        shape = shape,
        clip = false,
        ambientColor = Color.Black.copy(alpha = .32f),
        spotColor = Color.Black.copy(alpha = .36f)
    )
    val lens = raised.clip(shape).background(fill).border(.75.dp, rim, shape)
    if (!liquid) return lens

    // Observe presses without consuming a down, text selection, scroll or long press.
    val shine = remember { mutableFloatStateOf(.23f) }
    val reflect = if (ModernUi.economical) Modifier else Modifier.pointerInput(Unit) {
        try {
            awaitPointerEventScope {
                while (true) {
                    val press = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.pressed }
                    shine.floatValue = if (press == null) .23f else (press.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                }
            }
        } finally {
            shine.floatValue = .23f
        }
    }
    return lens.then(reflect).drawWithCache {
        val radius = (if (composer) 76.dp else 46.dp).toPx()
        val glint = Brush.radialGradient(
            listOf(Color.White.copy(alpha = if (dark) .12f else .55f), Color.Transparent),
            center = Offset.Zero, radius = radius
        )
        val wash = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = if (dark) .045f else .35f), Color.Transparent),
            endY = size.height.coerceIn(1f, 24.dp.toPx())
        )
        onDrawBehind {
            drawRect(wash)
            // Transform the cached reflection only. No gradient construction in the drag path.
            withTransform(
                transformBlock = {
                    translate(size.width * shine.floatValue, 0f)
                    scale(1f, .09f, Offset.Zero)
                }
            ) { drawCircle(glint, radius = radius, center = Offset.Zero) }
        }
    }
}
