package studio.sniffa.hideandseek.client.ui.title.winter.backdrop

import net.minecraft.client.gui.GuiGraphicsExtractor
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.argb
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.hash
import kotlin.math.sin
import kotlin.math.sqrt

object CreditsNight {

    private const val MOON_R = 15
    private const val MOON = 0xF1EEDD
    private const val MOON_SEA = 0xD8D6C8
    private const val MOON_GLOW = 0xBFD2FF
    private const val GLOW_STEPS = 16
    private const val GLOW_STEP = 2
    private const val GLOW_ALPHA = 4

    private const val FAR_TREES = 0xFF1C2A52.toInt()
    private const val NEAR_TREES = 0xFF111B39.toInt()
    private const val MIST = 0x5A7BB8
    private const val MIST_ALPHA = 46
    private const val MIST_HEIGHT = 70
    private const val WINDOW = 0xFFC465
    private const val WINDOW_EVERY = 9

    private val CRATERS = arrayOf(
        intArrayOf(-7, -5, 3), intArrayOf(4, -8, 2), intArrayOf(6, 3, 4), intArrayOf(-4, 6, 2), intArrayOf(-10, 3, 1), intArrayOf(0, -1, 1),
    )

    fun moon(graphics: GuiGraphicsExtractor, x: Int, y: Int) {
        for (step in GLOW_STEPS downTo 1) disc(graphics, x, y, MOON_R + step * GLOW_STEP, argb(GLOW_ALPHA, MOON_GLOW))
        disc(graphics, x, y, MOON_R, argb(0xFF, MOON))
        for ((dx, dy, r) in CRATERS) disc(graphics, x + dx, y + dy, r, argb(0xFF, MOON_SEA))
    }

    private fun disc(graphics: GuiGraphicsExtractor, x: Int, y: Int, radius: Int, colour: Int) {
        for (dy in -radius..radius) {
            val half = sqrt((radius * radius + radius - dy * dy).toFloat()).toInt()
            graphics.fill(x - half, y + dy, x + half + 1, y + dy + 1, colour)
        }
    }

    fun forest(graphics: GuiGraphicsExtractor, width: Int, height: Int, now: Long) {
        trees(graphics, width, height - 38, 13, 20, 24, 71, FAR_TREES)
        graphics.fillGradient(0, height - 26 - MIST_HEIGHT, width, height - 26, argb(0, MIST), argb(MIST_ALPHA, MIST))
        trees(graphics, width, height - 24, 19, 16, 22, 83, NEAR_TREES)
        windows(graphics, width, height, now)
    }

    private fun trees(graphics: GuiGraphicsExtractor, width: Int, ground: Int, gap: Int, least: Int, spread: Int, salt: Int, colour: Int) {
        for (index in 0..width / gap + 1) {
            val seed = hash(index, salt)
            val x = index * gap + seed % 7 - 3
            val tall = least + seed / 11 % spread
            val top = ground - tall
            for (row in 0 until tall step 2) {
                val half = 1 + row % 8 / 2 + row / 5
                graphics.fill(x - half, top + row, x + half + 1, top + row + 2, colour)
            }
        }
        graphics.fill(0, ground, width, ground + 40, colour)
    }

    private fun windows(graphics: GuiGraphicsExtractor, width: Int, height: Int, now: Long) {
        for (index in 0..width / 19 step WINDOW_EVERY) {
            val x = index * 19 + 60 + hash(index, 5) % 40
            val y = height - 40 - hash(index, 9) % 6
            val warm = 0.85 + 0.15 * sin(now / 900.0 + index)
            graphics.fill(x - 4, y - 3, x + 7, y + 6, argb((26 * warm).toInt(), WINDOW))
            graphics.fill(x - 2, y - 1, x + 5, y + 4, argb((40 * warm).toInt(), WINDOW))
            graphics.fill(x, y, x + 1, y + 3, argb((235 * warm).toInt(), WINDOW))
            graphics.fill(x + 2, y, x + 3, y + 3, argb((235 * warm).toInt(), WINDOW))
        }
    }
}
