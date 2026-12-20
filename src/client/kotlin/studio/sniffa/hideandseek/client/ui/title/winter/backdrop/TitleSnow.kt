package studio.sniffa.hideandseek.client.ui.title.winter.backdrop

import net.minecraft.client.gui.GuiGraphicsExtractor
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.argb
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.floorMod
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.hash
import kotlin.math.sin

object TitleSnow {

    data class Layer(
        val count: Int,
        val size: Int,
        val minSpeed: Float,
        val spread: Float,
        val sway: Float,
        val alpha: Int,
        val salt: Int,
    )

    val FAR = Layer(110, 1, 9f, 7f, 6f, 0x90, 11)
    val MID = Layer(55, 2, 17f, 9f, 10f, 0xC0, 23)
    val NEAR = Layer(16, 3, 30f, 12f, 16f, 0xE6, 37)

    fun fall(graphics: GuiGraphicsExtractor, width: Int, height: Int, now: Long, layer: Layer) {
        val seconds = now / 1000.0
        val fall = height + 12
        for (i in 0 until layer.count) {
            val seed = hash(i, layer.salt)
            val speed = layer.minSpeed + (seed % 1000) / 1000f * layer.spread
            val y = floorMod(seconds * speed + seed % fall, fall.toDouble()) - 6
            val drift = sin(seconds * 0.7 + i * 0.37) * layer.sway + seconds * layer.sway * 0.35
            val x = floorMod((seed / 7 % width) + drift, width.toDouble()).toInt()
            val top = y.toInt()
            val colour = argb(layer.alpha, 0xFFFFFF)
            when (layer.size) {
                1 -> graphics.fill(x, top, x + 1, top + 1, colour)
                2 -> graphics.fill(x, top, x + 2, top + 2, colour)
                else -> {
                    graphics.fill(x - 1, top, x + 2, top + 1, colour)
                    graphics.fill(x, top - 1, x + 1, top + 2, colour)
                    graphics.fill(x - 2, top - 2, x - 1, top - 1, argb(layer.alpha / 2, 0xFFFFFF))
                    graphics.fill(x + 2, top + 2, x + 3, top + 3, argb(layer.alpha / 2, 0xFFFFFF))
                }
            }
        }
    }
}
