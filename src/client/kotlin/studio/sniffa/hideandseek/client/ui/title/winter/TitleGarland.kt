package studio.sniffa.hideandseek.client.ui.title.winter

import net.minecraft.client.gui.GuiGraphicsExtractor
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.BULBS
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.argb
import kotlin.math.abs
import kotlin.math.sin

object TitleGarland {

    private const val WIRE = 0xFF16301C.toInt()

    fun draw(graphics: GuiGraphicsExtractor, width: Int, now: Long) {
        val spans = maxOf(2, width / 140)
        val span = width / spans.toFloat()
        val sag = 9f
        val top = 2
        fun wireY(x: Float): Float {
            val t = (x % span) / span * 2f - 1f
            return top + sag * (1f - t * t)
        }
        for (x in 0 until width) {
            val y = wireY(x.toFloat()).toInt()
            graphics.fill(x, y, x + 1, y + 1, WIRE)
        }
        var i = 0
        var x = 6f
        while (x < width - 2) {
            val y = wireY(x).toInt()
            val colour = BULBS[i % BULBS.size]
            val phase = sin(now / 450.0 + i * 1.3)
            val lit = phase > -0.35
            val bulbX = x.toInt()
            graphics.fill(bulbX, y + 1, bulbX + 2, y + 2, 0xFF2A2A2A.toInt())
            if (lit) {
                val glow = (40 + 50 * abs(phase)).toInt()
                graphics.fill(bulbX - 2, y, bulbX + 4, y + 7, argb(glow / 2, colour))
                graphics.fill(bulbX - 1, y + 1, bulbX + 3, y + 6, argb(glow, colour))
            }
            graphics.fill(bulbX, y + 2, bulbX + 2, y + 5, argb(if (lit) 0xFF else 0x90, colour))
            if (lit) {
                graphics.fill(bulbX, y + 2, bulbX + 1, y + 3, argb(0xC0, 0xFFFFFF))
            }
            x += 13f
            i++
        }
    }
}
