package ai.antigem.desktop.shell

import ai.antigem.desktop.profile.*
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import java.awt.Toolkit
import kotlinx.serialization.Serializable

@Serializable
internal data class Placement(
    val x: Int, val y: Int, val width: Int, val height: Int,
    val profile: ProfileId? = null, val endpoint: EndpointId? = null, val peer: String? = null,
) {
    init {
        require((profile == null) == (endpoint == null))
        require(peer == null || profile != null && peer.matches(Regex("[0-9a-f]{64}")))
    }

    /** Work in AWT logical coordinates, including negative multi-monitor origins. */
    fun clamp(displays: List<Rectangle>): Placement {
        val visible = displays.filter { !it.isEmpty }
        val saved = Rectangle(x, y, width, height)
        fun area(screen: Rectangle): Long {
            val common = screen.intersection(saved)
            return if (common.isEmpty) 0 else common.width.toLong() * common.height
        }
        val screen = requireNotNull(visible.maxByOrNull(::area))
        val w = width.coerceAtLeast(380).coerceAtMost(screen.width)
        val h = height.coerceAtLeast(360).coerceAtMost(screen.height)
        val centered = area(screen) == 0L
        return copy(
            x = if (centered) screen.x + (screen.width - w) / 2 else x.coerceIn(screen.x, screen.x + screen.width - w),
            y = if (centered) screen.y + (screen.height - h) / 2 else y.coerceIn(screen.y, screen.y + screen.height - h),
            width = w, height = h,
        )
    }

    companion object {
        fun desktop() = GraphicsEnvironment.getLocalGraphicsEnvironment().run {
            (listOf(defaultScreenDevice) + screenDevices).distinct().map {
                val config = it.defaultConfiguration
                val bounds = config.bounds
                val insets = Toolkit.getDefaultToolkit().getScreenInsets(config)
                Rectangle(bounds.x + insets.left, bounds.y + insets.top,
                    bounds.width - insets.left - insets.right, bounds.height - insets.top - insets.bottom)
            }
        }

        fun initial() = Placement(Int.MIN_VALUE, Int.MIN_VALUE, 1060, 720)
    }
}
