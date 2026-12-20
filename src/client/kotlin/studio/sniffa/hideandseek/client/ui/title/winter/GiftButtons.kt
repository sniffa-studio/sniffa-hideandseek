package studio.sniffa.hideandseek.client.ui.title.winter

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.network.chat.contents.TranslatableContents
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.argb
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.hash
import kotlin.math.abs
import kotlin.math.sin

object GiftButtons {

    const val GIFT_MIN_WIDTH = 60
    private const val RIBBON_INSET = 14
    private const val PRIMARY_KEY = "menu.hideandseek.join_event"

    class Wrap(val base: Int, val light: Int, val dark: Int, val outline: Int)

    val WRAPS = arrayOf(
        Wrap(0xFFB3122F.toInt(), 0xFFD62A47.toInt(), 0xFF7E0A20.toInt(), 0xFF3A0610.toInt()),
        Wrap(0xFF1E7A3F.toInt(), 0xFF2E9E55.toInt(), 0xFF125128.toInt(), 0xFF07240F.toInt()),
    )
    private const val RIBBON = 0xFFE8B33A.toInt()
    private const val RIBBON_DARK = 0xFFA8761C.toInt()
    private const val RIBBON_LIGHT = 0xFFFFE07A.toInt()
    private const val SNOW = 0xFFF2F6FF.toInt()
    private const val SNOW_SHADE = 0xFFDCE7F6.toInt()
    private const val ICE = 0xFFA9DEFF.toInt()

    fun cap(graphics: GuiGraphicsExtractor, button: AbstractWidget) {
        val left = button.x
        val right = button.x + button.width
        val top = button.y
        graphics.fill(left, top - 1, right, top + 2, SNOW)
        graphics.fill(left + 1, top + 2, right - 1, top + 3, SNOW_SHADE)
        var x = left
        while (x < right) {
            val bump = hash(x / 3, button.y) % 4
            if (bump > 0) {
                val w = minOf(3, right - x)
                graphics.fill(x, top - 1 - bump, x + w, top - 1, SNOW)
            }
            if (hash(x, button.y + 7) % 11 == 0 && x > left + 2 && x < right - 3) {
                val drip = 1 + hash(x, 3) % 3
                graphics.fill(x, top + 3, x + 1, top + 3 + drip, ICE)
            }
            x += 3
        }
    }

    fun primary(button: AbstractWidget): Boolean =
        (button.message.contents as? TranslatableContents)?.key == PRIMARY_KEY

    fun wrap(graphics: GuiGraphicsExtractor, button: AbstractWidget, paper: Wrap, ribbon: Boolean) {
        val x = button.x
        val y = button.y
        val r = x + button.width
        val b = y + button.height
        val hot = button.isHoveredOrFocused
        if (hot) {
            graphics.fill(x - 2, y - 2, r + 2, b + 2, argb(0x70, RIBBON_LIGHT))
        }
        graphics.fill(x, y, r, b, paper.outline)
        graphics.fill(x + 1, y + 1, r - 1, b - 1, if (hot) paper.light else paper.base)
        graphics.fill(x + 1, y + 1, r - 1, y + 2, paper.light)
        graphics.fill(x + 1, b - 3, r - 1, b - 1, paper.dark)
        val rx = x + RIBBON_INSET
        if (ribbon) {
            graphics.fill(rx, y + 1, rx + 4, b - 1, RIBBON)
            graphics.fill(rx, y + 1, rx + 1, b - 1, RIBBON_DARK)
            graphics.fill(rx + 3, y + 1, rx + 4, b - 1, RIBBON_DARK)
            graphics.fill(rx + 1, y + 1, rx + 2, b - 1, RIBBON_LIGHT)
        }
        val font = Minecraft.getInstance().font
        val colour = when {
            !button.active -> 0xFFA0A0A0.toInt()
            hot -> RIBBON_LIGHT
            else -> 0xFFFFFFFF.toInt()
        }
        val textX = if (ribbon) rx + 4 + (r - rx - 4) / 2 else x + button.width / 2
        graphics.centeredText(font, button.message, textX, y + (button.height - 8) / 2, colour)
    }

    fun bow(graphics: GuiGraphicsExtractor, button: AbstractWidget, now: Long) {
        val rx = button.x + RIBBON_INSET
        val top = button.y
        val lift = if (button.isHoveredOrFocused) (2 * abs(sin(now / 120.0))).toInt() else 0
        val y = top - 4 - lift
        graphics.fill(rx - 5, y - 1, rx, y + 4, RIBBON_DARK)
        graphics.fill(rx - 4, y, rx, y + 3, RIBBON)
        graphics.fill(rx + 4, y - 1, rx + 9, y + 4, RIBBON_DARK)
        graphics.fill(rx + 4, y, rx + 8, y + 3, RIBBON)
        graphics.fill(rx, y + 1, rx + 4, y + 5, RIBBON_DARK)
        graphics.fill(rx + 1, y + 2, rx + 3, y + 4, RIBBON_LIGHT)
        graphics.fill(rx - 3, y + 4, rx - 1, y + 7, RIBBON)
        graphics.fill(rx + 5, y + 4, rx + 7, y + 7, RIBBON)
    }
}
