package studio.sniffa.hideandseek.client.ui.title

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.AbstractButton
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.resources.Identifier
import net.minecraft.util.Util
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.ui.title.winter.GiftButtons
import studio.sniffa.hideandseek.client.ui.title.winter.garland.TitleGarland
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.argb
import studio.sniffa.hideandseek.client.ui.title.winter.backdrop.TitleGround
import studio.sniffa.hideandseek.client.ui.title.winter.backdrop.TitleSky
import studio.sniffa.hideandseek.client.ui.title.winter.backdrop.TitleSky.NIGHT
import studio.sniffa.hideandseek.client.ui.title.winter.backdrop.TitleSnow
import studio.sniffa.hideandseek.client.ui.title.winter.backdrop.TitleSnow.FAR
import studio.sniffa.hideandseek.client.ui.title.winter.backdrop.TitleSnow.MID
import studio.sniffa.hideandseek.client.ui.title.winter.backdrop.TitleSnow.NEAR

object WinterScene {

    private val LOGO: Identifier = HideAndSeek.id("textures/ui/xmas/logo.png")

    private const val LOGO_W = 1200
    private const val LOGO_H = 330
    private const val LOGO_SHOWN_W = 280
    private const val LOGO_GAP = 10
    private const val LOGO_EDGE = 20

    const val SIGN_LIFT = 22

    @JvmStatic
    fun back(graphics: GuiGraphicsExtractor, width: Int, height: Int) {
        val now = Util.getMillis()
        TitleSky.backdrop(graphics, width, height)
        graphics.fill(0, 0, width, height, argb(0x30, NIGHT))
        graphics.fillGradient(0, 0, width, height * 2 / 5, argb(0x96, NIGHT), argb(0x00, NIGHT))
        graphics.fillGradient(0, height * 2 / 5, width, height, argb(0x00, NIGHT), argb(0xB4, NIGHT))
        TitleSky.aurora(graphics, width, height, now)
        TitleSky.stars(graphics, width, height, now)
        TitleSnow.fall(graphics, width, height, now, FAR)
        TitleSnow.fall(graphics, width, height, now, MID)
        TitleGround.draw(graphics, width, height)
    }

    fun front(graphics: GuiGraphicsExtractor, width: Int, height: Int, widgets: List<AbstractWidget>) {
        val now = Util.getMillis()
        val gifts = widgets.filter { it.visible && it is AbstractButton && it.width >= GiftButtons.GIFT_MIN_WIDTH }
        val main = gifts.filter { GiftButtons.primary(it) }
        gifts.forEach { button -> GiftButtons.wrap(graphics, button, if (GiftButtons.primary(button)) GiftButtons.WRAPS[0] else GiftButtons.WRAPS[1], GiftButtons.primary(button)) }
        widgets.filter { it.visible && it is AbstractButton }.forEach { GiftButtons.cap(graphics, it) }
        main.forEach { GiftButtons.bow(graphics, it, now) }
        TitleGarland.draw(graphics, width, now)
        TitleSnow.fall(graphics, width, height, now, NEAR)
    }

    fun drift(graphics: GuiGraphicsExtractor, width: Int, height: Int) {
        TitleSnow.fall(graphics, width, height, Util.getMillis(), FAR)
    }

    fun lights(graphics: GuiGraphicsExtractor, width: Int) {
        TitleGarland.draw(graphics, width, Util.getMillis())
    }

    @JvmStatic
    fun logo(graphics: GuiGraphicsExtractor, width: Int, height: Int, alpha: Float) {
        val w = minOf(LOGO_SHOWN_W, width - LOGO_EDGE * 2)
        val h = w * LOGO_H / LOGO_W
        val buttonsTop = height / 4 + 48
        val x = (width - w) / 2
        val y = maxOf(4, buttonsTop - h - LOGO_GAP)
        val colour = ((alpha.coerceIn(0f, 1f) * 255).toInt() shl 24) or 0xFFFFFF
        graphics.blit(RenderPipelines.GUI_TEXTURED, LOGO, x, y, 0f, 0f, w, h, LOGO_W, LOGO_H, LOGO_W, LOGO_H, colour)
    }
}
