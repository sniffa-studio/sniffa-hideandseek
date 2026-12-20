package studio.sniffa.hideandseek.client.map.screen

import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.navigation.ScreenRectangle
import studio.sniffa.hideandseek.client.map.MapOverlay

object MapCompass {

    private const val ROSE_RADIUS = 20.0
    private const val ROSE_INSET = 46
    private const val GOLD = 0xFFE8B33A.toInt()
    private const val SNOW = 0xFFF2F6FF.toInt()
    private const val HOLLY = 0xFFE0384F.toInt()

    fun draw(graphics: GuiGraphicsExtractor, font: Font, sheet: ScreenRectangle) {
        val centreX = sheet.right() - ROSE_INSET.toDouble()
        val centreY = sheet.top() + ROSE_INSET.toDouble()

        MapOverlay.circle(
            graphics,
            MapOverlay.ROSE,
            MapOverlay.boxAround(centreX, centreY, ROSE_RADIUS * 1.6),
            centreX, centreY, ROSE_RADIUS,
            GOLD,
        )

        val letters = ROSE_RADIUS.toInt() + 7
        mark(graphics, font, "N", centreX, centreY - letters)
        mark(graphics, font, "S", centreX, centreY + letters)
        mark(graphics, font, "W", centreX - letters, centreY)
        mark(graphics, font, "O", centreX + letters, centreY)
    }

    private fun mark(graphics: GuiGraphicsExtractor, font: Font, letter: String, atX: Double, atY: Double) {
        graphics.text(
            font, letter,
            (atX - font.width(letter) / 2.0).toInt(),
            (atY - font.lineHeight / 2.0).toInt(),
            if (letter == "N") HOLLY else SNOW, true,
        )
    }
}
