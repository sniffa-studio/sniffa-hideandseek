package studio.sniffa.hideandseek.client.ui.title.winter.backdrop

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.argb
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.blend
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.hash
import kotlin.math.sin

object TitleSky {

    private val BACKGROUND: Identifier = HideAndSeek.id("textures/ui/xmas/background.png")
    private const val BACKGROUND_W = 1920
    private const val BACKGROUND_H = 1080

    const val NIGHT = 0x081430

    fun backdrop(graphics: GuiGraphicsExtractor, width: Int, height: Int) {
        val scale = maxOf(width / BACKGROUND_W.toDouble(), height / BACKGROUND_H.toDouble())
        val w = kotlin.math.ceil(BACKGROUND_W * scale).toInt()
        val h = kotlin.math.ceil(BACKGROUND_H * scale).toInt()
        val x = (width - w) / 2
        val y = (height - h) / 2
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, x, y, 0f, 0f, w, h,
            BACKGROUND_W, BACKGROUND_H, BACKGROUND_W, BACKGROUND_H)
    }

    fun stars(graphics: GuiGraphicsExtractor, width: Int, height: Int, now: Long) {
        val sky = height * 2 / 5
        for (i in 0 until 48) {
            val x = hash(i, 3) % width
            val y = 4 + hash(i, 5) % sky.coerceAtLeast(1)
            val twinkle = 0.5 + 0.5 * sin(now / 700.0 + i * 1.9)
            val alpha = (60 + 170 * twinkle).toInt()
            graphics.fill(x, y, x + 1, y + 1, argb(alpha, 0xFFFFFF))
            if (i % 9 == 0 && twinkle > 0.8) {
                graphics.fill(x - 1, y, x + 2, y + 1, argb(alpha / 3, 0xFFFFFF))
                graphics.fill(x, y - 1, x + 1, y + 2, argb(alpha / 3, 0xFFFFFF))
            }
        }
    }

    fun aurora(graphics: GuiGraphicsExtractor, width: Int, height: Int, now: Long) {
        val t = now / 1000.0
        val base = height * 0.18
        var x = 0
        while (x < width) {
            val centre = (base + 9 * sin(x / 70.0 + t * 0.25) + 5 * sin(x / 27.0 - t * 0.45)).toInt()
            val strength = 0.5 + 0.5 * sin(x / 95.0 + t * 0.3)
            val alpha = (22 + 74 * strength).toInt()
            val reach = (18 + 30 * strength).toInt()
            val mix = (0.5 + 0.5 * sin(x / 160.0 + t * 0.12))
            val colour = blend(0x3BFF9A, 0x8A6BFF, mix)
            graphics.fillGradient(x, centre - reach, x + 2, centre, argb(0, colour), argb(alpha, colour))
            graphics.fillGradient(x, centre, x + 2, centre + 5, argb(alpha, colour), argb(0, colour))
            x += 2
        }
    }
}
