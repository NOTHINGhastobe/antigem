package ai.antigem.ui.components

import ai.antigem.theme.AppColors
import ai.antigem.theme.ModernUi
import ai.antigem.theme.hasThemeWallpaper
import ai.antigem.theme.isAppInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.random.Random

/** Artwork for the empty screen only. All paths and gradients are built once per size/theme. */
@Composable
internal fun NewChatEmblem() {
    if (!ModernUi.artwork || hasThemeWallpaper()) return
    val dark = isAppInDarkTheme()
    val blue = lerp(AppColors.info, Color(0xFF71DEFF), .68f)
    val violet = lerp(AppColors.accentAlt, Color(0xFFB0A0FF), .66f)
    Box(Modifier.fillMaxWidth().height(112.dp).drawWithCache {
        val w = size.width
        val mid = size.height * .55f
        val center = Offset(w / 2f, mid)
        val light = Brush.radialGradient(listOf(blue.copy(alpha = .13f), Color.Transparent), center, mid)
        val wave = Brush.horizontalGradient(listOf(Color.Transparent, blue, violet, Color.Transparent))
        val count = if (ModernUi.economical) 8 else 20
        val paths = List(count) { i ->
            val shift = (i.toFloat() / count) * 36.dp.toPx()
            Path().apply {
                moveTo(0f, mid - 26.dp.toPx() + shift)
                cubicTo(w * .21f, mid - shift, w * .30f, mid + 42.dp.toPx() - shift, center.x, mid)
                cubicTo(w * .70f, mid - 42.dp.toPx() + shift, w * .79f, mid + shift, w, mid - 28.dp.toPx() + shift)
                moveTo(0f, mid + 28.dp.toPx() - shift)
                cubicTo(w * .23f, mid + shift, w * .30f, mid - 32.dp.toPx() + shift, center.x, mid)
                cubicTo(w * .72f, mid + 32.dp.toPx() - shift, w * .86f, mid + 24.dp.toPx() - shift, w, mid - 18.dp.toPx())
            }
        }
        val line = Stroke(width = .6.dp.toPx())
        val random = Random(17)
        val stars = List(if (ModernUi.economical) 12 else 40) {
            Offset(w * random.nextFloat(), size.height * random.nextFloat())
        }
        val scale = .68.dp.toPx()
        fun facet(a: Offset, b: Offset, c: Offset, from: Color, to: Color): Pair<Path, Brush> {
            val path = Path().apply {
                moveTo(a.x, a.y)
                lineTo(b.x, b.y)
                lineTo(c.x, c.y)
                close()
            }
            return path to Brush.linearGradient(listOf(from, to), a, c)
        }
        val a = Offset(-43f, -3f)
        val b = Offset(-25f, -27f)
        val c = Offset(0f, -27f)
        val d = Offset(25f, -27f)
        val e = Offset(43f, -3f)
        val u = Offset(-12f, -3f)
        val v = Offset(12f, -3f)
        val tip = Offset(0f, 43f)
        val deep = Color(0xFF424185)
        val pearl = if (dark) Color.White else Color(0xFFD8EAFF)
        val facets = listOf(
            facet(a, u, b, Color(0xFF337FBE), blue),
            facet(b, c, u, pearl, blue),
            facet(c, u, v, pearl, violet),
            facet(c, v, d, blue, violet),
            facet(d, v, e, deep, violet),
            facet(Offset(-43f, 4f), Offset(-12f, 4f), tip, blue, deep),
            facet(Offset(-12f, 4f), Offset(12f, 4f), tip, violet, deep),
            facet(Offset(43f, 4f), Offset(12f, 4f), tip, violet, Color(0xFF384D9A))
        )
        val ray = Brush.horizontalGradient(listOf(Color.Transparent, blue, pearl, violet, Color.Transparent), -64f, 64f)
        onDrawBehind {
            drawRect(light)
            for (star in stars) drawCircle(violet, .6.dp.toPx(), star, alpha = .49f)
            paths.forEachIndexed { i, path ->
                drawPath(path, wave, alpha = if (i == 0) .65f else .07f, style = line)
            }
            withTransform({
                translate(center.x, center.y)
                scale(scale, scale, Offset.Zero)
            }) {
                for ((path, fill) in facets) drawPath(path, fill)
                drawLine(ray, Offset(-64f, .5f), Offset(64f, .5f), strokeWidth = 2f)
            }
        }
    })
}
