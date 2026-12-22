package studio.sniffa.hideandseek.client.ui.title.winter.garland

import net.minecraft.client.gui.GuiGraphicsExtractor
import kotlin.math.abs
import kotlin.math.sin

object TitleGarland {

    private const val WIRE = 0xFF16301C.toInt()
    private const val WIRE_LIGHT = 0xFF2F5A3A.toInt()

    private const val SPAN_WIDTH = 140
    private const val SAG = 9f
    private const val TOP = 1
    private const val BULB_SPACING = 16
    private const val FIRST_BULB = 7

    private const val TWINKLE_MILLIS = 450.0
    private const val TWINKLE_SHIFT = 1.3
    private const val LIT_ABOVE = -0.35

    fun draw(graphics: GuiGraphicsExtractor, width: Int, now: Long) {
        val span = width / maxOf(2, width / SPAN_WIDTH).toFloat()

        for (x in 0 until width) {
            val y = wireY(x, span)
            graphics.fill(x, y, x + 1, y + 1, WIRE_LIGHT)
            graphics.fill(x, y + 1, x + 1, y + 2, WIRE)
        }

        for ((index, x) in (FIRST_BULB until width step BULB_SPACING).withIndex()) {
            val phase = sin(now / TWINKLE_MILLIS + index * TWINKLE_SHIFT)
            val bulb = GarlandBulb.entries[index % GarlandBulb.entries.size]
            bulb.draw(graphics, x, wireY(x, span) + 1, phase > LIT_ABOVE, 0.5f + 0.5f * abs(phase).toFloat())
        }
    }

    private fun wireY(x: Int, span: Float): Int {
        val across = (x % span) / span * 2f - 1f
        return (TOP + SAG * (1f - across * across)).toInt()
    }
}
