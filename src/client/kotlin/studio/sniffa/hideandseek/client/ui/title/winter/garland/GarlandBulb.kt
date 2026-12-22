package studio.sniffa.hideandseek.client.ui.title.winter.garland

import net.minecraft.client.gui.GuiGraphicsExtractor
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.argb

enum class GarlandBulb(private val outline: Int, private val dark: Int, private val base: Int, private val light: Int) {
    RED(0x5A0E1C, 0x9A162F, 0xD82C47, 0xFF8088),
    GOLD(0x5E3614, 0xB87424, 0xF0B840, 0xFFE79A),
    GREEN(0x0E3F24, 0x1D7A41, 0x38B565, 0x9CEBB0),
    BLUE(0x14305E, 0x2A62B0, 0x4C9CF2, 0xB0DCFF);

    fun draw(graphics: GuiGraphicsExtractor, centre: Int, top: Int, lit: Boolean, glow: Float) {
        if (lit) halo(graphics, centre, top, glow)
        SHAPE.forEachIndexed { row, pixels ->
            pixels.forEachIndexed { column, pixel ->
                val colour = when (pixel) {
                    'c' -> CAP
                    'C' -> CAP_LIGHT
                    'o' -> outline
                    'd' -> if (lit) dark else outline
                    'm' -> if (lit) base else dark
                    'l' -> if (lit) light else base
                    'h' -> if (lit) SHINE else base
                    else -> return@forEachIndexed
                }
                val x = centre - REACH + column
                graphics.fill(x, top + row, x + 1, top + row + 1, argb(OPAQUE, colour))
            }
        }
    }

    private fun halo(graphics: GuiGraphicsExtractor, centre: Int, top: Int, glow: Float) {
        val alpha = (HALO_ALPHA * glow).toInt()
        val from = top + CAP_ROWS
        val to = top + SHAPE.size
        for (step in 1..HALO_STEPS) {
            val colour = argb(alpha, base)
            graphics.fill(centre - REACH - step, from, centre + REACH + 1 + step, to - 1, colour)
            graphics.fill(centre - REACH + 1, from - step, centre + REACH, from, colour)
            graphics.fill(centre - REACH + 1, to - 1, centre + REACH, to - 1 + step, colour)
        }
    }

    private companion object {
        val SHAPE = listOf(
            ".cCc.",
            ".ccc.",
            "ohlmo",
            "olmmo",
            "ommdo",
            ".odo.",
            "..o..",
        )
        const val REACH = 2
        const val CAP_ROWS = 2
        const val CAP = 0x1F3B28
        const val CAP_LIGHT = 0x3D6B4A
        const val SHINE = 0xFFFFFF
        const val OPAQUE = 0xFF
        const val HALO_STEPS = 3
        const val HALO_ALPHA = 34f
    }
}
