package studio.sniffa.hideandseek.client.ui.hud.role

import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHudStyle.LETTER_GAP

object SpacedText {

    fun width(font: Font, text: String): Int =
        text.sumOf { font.width(it.toString()) } + LETTER_GAP * (text.length - 1).coerceAtLeast(0)

    fun draw(graphics: GuiGraphicsExtractor, font: Font, text: String, atX: Int, atY: Int, colour: Int, shadow: Boolean = true): Int {
        var x = atX
        for (character in text) {
            val piece = character.toString()
            graphics.text(font, piece, x, atY, colour, shadow)
            x += font.width(piece) + LETTER_GAP
        }
        return x - LETTER_GAP
    }
}
