package studio.sniffa.hideandseek.client.cinema.film

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import studio.sniffa.hideandseek.client.cinema.film.script.RoundFilms
import studio.sniffa.hideandseek.client.math.Easing.smooth
import studio.sniffa.hideandseek.client.ui.hud.Vignette
import studio.sniffa.hideandseek.client.ui.text.ShineText
import studio.sniffa.hideandseek.client.ui.theme.Palette

object FilmBars {

    private const val BARS_MILLIS = 600f
    private const val CAPTION_SCALE = 2f
    private const val CAPTION_FADE_MILLIS = 300f
    private const val CAPTION_PADDING = 6f
    private const val OPENING_CARD_FADE_MILLIS = 700f
    private const val FLASH_DIM = 0.6f
    private const val FLASH_DIM_IN_MILLIS = 600f
    private const val FLASH_MILLIS = 450f
    private const val FLASH_PEAK = 0.85f
    private const val CARD_TITLE = "ʜɪᴅᴇ & ꜱᴇᴇᴋ"
    private const val CARD_LINE = "ᴡᴇɪʜɴᴀᴄʜᴛᴇɴ"
    private const val CARD_SCALE = 4f
    private const val BLACK = 0xFF050608.toInt()
    private const val PLACE_GREY = 0xFF9AA4AE.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()

    fun draw(graphics: GuiGraphicsExtractor, playing: Film) {
        val now = System.currentTimeMillis() - playing.startedAt
        drawCard(graphics, playing, now)
        val opening = (now / BARS_MILLIS).coerceIn(0f, 1f)
        val closing = ((playing.length - now) / BARS_MILLIS).coerceIn(0f, 1f)
        val amount = smooth(minOf(opening, closing))

        val width = graphics.guiWidth()
        val height = graphics.guiHeight()
        val font = Minecraft.getInstance().font
        val needed = playing.captions.maxOfOrNull { captionHeight(it, if (playing.moves) CAPTION_SCALE else 1f, font.lineHeight.toFloat()) } ?: 0f
        val bar = (height * playing.barShare * amount).toInt()
        val bottom = (maxOf(height * playing.barShare, needed + CAPTION_PADDING * 2f) * amount).toInt()
        if (bar <= 0) {
            return
        }

        graphics.fill(0, 0, width, bar, BLACK)
        graphics.fill(0, height - bottom, width, height, BLACK)

        drawTitle(graphics, font, playing, width, bar, amount, now)
        drawCaption(graphics, font, playing, now, amount, height, bottom)
    }

    private fun drawTitle(graphics: GuiGraphicsExtractor, font: Font, playing: Film, width: Int, bar: Int, amount: Float, now: Long) {
        if (playing.title.isEmpty()) return
        if (playing.title == RoundFilms.ROUND_OPENS) {
            ShineText.drawCentred(graphics, font, playing.title, width / 2f, (bar - font.lineHeight) / 2f,
                ShineText.Style.XMAS, amount, now, stagger = true, bounce = true)
        } else {
            graphics.text(font, playing.title, (width - font.width(playing.title)) / 2, (bar - font.lineHeight) / 2,
                Vignette.alpha(Palette.GOLD, amount), false)
        }
    }

    private fun drawCaption(graphics: GuiGraphicsExtractor, font: Font, playing: Film, now: Long, amount: Float, height: Int, bottom: Int) {
        val caption = playing.captions.lastOrNull { it.at <= now } ?: return
        val shown = ((now - caption.at) / CAPTION_FADE_MILLIS).coerceIn(0f, 1f) * amount
        val scale = if (playing.moves) CAPTION_SCALE else 1f
        val centreY = height - bottom / 2f

        val since = now - caption.at
        if (caption.above.isNotEmpty()) {
            val line = font.lineHeight.toFloat()
            val nameHeight = line * scale
            val total = line + 2f + nameHeight + 2f + (if (caption.detail.isEmpty()) 0f else line)
            var y = centreY - total / 2f
            drawScaled(graphics, caption.above, y + line / 2f, 1f, Vignette.alpha(PLACE_GREY, shown))
            y += line + 2f
            drawScaled(graphics, caption.name, y + nameHeight / 2f, scale, Vignette.alpha(caption.colour, shown), caption.shine, shown, since)
            y += nameHeight + 2f
            if (caption.detail.isNotEmpty()) {
                drawScaled(graphics, caption.detail, y + line / 2f, 1f, Vignette.alpha(caption.detailColour, shown))
            }
            return
        }
        if (caption.detail.isEmpty()) {
            drawScaled(graphics, caption.name, centreY, scale, Vignette.alpha(caption.colour, shown), caption.shine, shown, since)
            return
        }
        drawScaled(graphics, caption.name, centreY - font.lineHeight * 0.45f * scale, scale, Vignette.alpha(caption.colour, shown),
            caption.shine, shown, since)
        drawScaled(graphics, caption.detail, centreY + font.lineHeight * 0.55f * scale, 1f, Vignette.alpha(Palette.TEXT, shown))
    }

    private fun drawCard(graphics: GuiGraphicsExtractor, playing: Film, now: Long) {
        val width = graphics.guiWidth()
        val height = graphics.guiHeight()
        if (playing.flashAt >= 0L) {
            if (now < playing.flashAt) {
                val dim = FLASH_DIM + (1f - FLASH_DIM) * (1f - smooth((now / FLASH_DIM_IN_MILLIS).coerceIn(0f, 1f)))
                graphics.fill(0, 0, width, height, Vignette.alpha(BLACK, dim))
            } else {
                val after = (now - playing.flashAt) / FLASH_MILLIS
                if (after < 1f) graphics.fill(0, 0, width, height, Vignette.alpha(WHITE, (1f - after) * FLASH_PEAK))
            }
        }
        if (playing.cardMillis <= 0L) return
        val backdrop = ((playing.length - now) / OPENING_CARD_FADE_MILLIS).coerceIn(0f, 1f)
        graphics.fill(0, 0, width, height, Vignette.alpha(BLACK, smooth(backdrop)))
        if (now >= playing.cardMillis) return
        val shown = ((playing.cardMillis - now) / OPENING_CARD_FADE_MILLIS).coerceIn(0f, 1f)
        val font = Minecraft.getInstance().font
        val textIn = (now / OPENING_CARD_FADE_MILLIS).coerceIn(0f, 1f) * shown
        graphics.pose().pushMatrix()
        graphics.pose().translate(width / 2f, height / 2f - font.lineHeight * CARD_SCALE * 0.6f)
        graphics.pose().scale(CARD_SCALE, CARD_SCALE)
        ShineText.drawCentred(graphics, font, CARD_TITLE, 0f, -font.lineHeight / 2f, ShineText.Style.XMAS, textIn, now, stagger = true, bounce = true)
        graphics.pose().popMatrix()
        drawScaled(graphics, CARD_LINE, height / 2f + font.lineHeight * 1.6f, 1.5f, Vignette.alpha(Palette.GOLD, textIn))
    }

    private fun captionHeight(caption: Caption, scale: Float, line: Float): Float {
        val name = line * scale
        val detail = if (caption.detail.isEmpty()) 0f else line + 2f
        val above = if (caption.above.isEmpty()) 0f else line + 2f
        return above + name + detail
    }

    private fun drawScaled(
        graphics: GuiGraphicsExtractor,
        text: String,
        centreY: Float,
        scale: Float,
        colour: Int,
        shine: ShineText.Style? = null,
        alpha: Float = 1f,
        since: Long = 0L,
    ) {
        val font = Minecraft.getInstance().font
        graphics.pose().pushMatrix()
        graphics.pose().translate(graphics.guiWidth() / 2f, centreY)
        graphics.pose().scale(scale, scale)
        if (shine != null) {
            ShineText.drawCentred(graphics, font, text, 0f, -font.lineHeight / 2f, shine, alpha, since)
        } else {
            graphics.text(font, text, -font.width(text) / 2, -font.lineHeight / 2, colour, true)
        }
        graphics.pose().popMatrix()
    }
}
