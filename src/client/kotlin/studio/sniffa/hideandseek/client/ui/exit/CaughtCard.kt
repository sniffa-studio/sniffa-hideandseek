package studio.sniffa.hideandseek.client.ui.exit

import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.ui.hud.Vignette
import studio.sniffa.hideandseek.client.ui.text.ShineText
import studio.sniffa.hideandseek.client.ui.theme.Palette
import kotlin.math.sin

object CaughtCard {

    private class Stat(val value: String, val label: String, val colour: Int)

    fun draw(graphics: GuiGraphicsExtractor, font: Font, centre: Int, middle: Int, result: CaughtExit.Result, fade: Float, elapsed: Long) {
        gift(graphics, centre, middle, fade, elapsed)
        headline(graphics, font, centre, middle, fade, elapsed)

        val ruleY = middle - RULE_LIFT
        val gold = Vignette.alpha(Palette.GOLD, fade)
        graphics.fill(centre - RULE_WIDTH / 2, ruleY, centre + RULE_WIDTH / 2, ruleY + 1, gold)
        graphics.fill(centre - 2, ruleY - 2, centre + 2, ruleY + 3, gold)

        val by = "von "
        val left = centre - (font.width(by) + font.width(result.seeker)) / 2
        val seekerY = middle - SEEKER_LIFT
        graphics.text(font, by, left, seekerY, Vignette.alpha(Palette.TEXT, fade), true)
        graphics.text(font, result.seeker, left + font.width(by), seekerY, Vignette.alpha(Palette.ERROR, fade), true)

        stats(graphics, font, centre, middle + STATS_DROP, stats(result), fade)
    }

    private fun gift(graphics: GuiGraphicsExtractor, centre: Int, middle: Int, fade: Float, elapsed: Long) {
        val pop = (elapsed / POP_MILLIS).coerceIn(0f, 1f)
        val size = (GIFT_SIZE * (1f + POP_SCALE * sin(pop * Math.PI.toFloat()) * (1f - pop))).toInt()
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, GIFT, centre - size / 2, middle - GIFT_LIFT - size / 2, size, size,
            Vignette.alpha(WHITE, fade))
    }

    private fun headline(graphics: GuiGraphicsExtractor, font: Font, centre: Int, middle: Int, fade: Float, elapsed: Long) {
        graphics.pose().pushMatrix()
        graphics.pose().translate(centre.toFloat(), (middle - HEADLINE_LIFT).toFloat())
        graphics.pose().scale(HEADLINE_SCALE, HEADLINE_SCALE)
        ShineText.draw(graphics, font, HEADLINE, -font.width(HEADLINE) / 2f, -font.lineHeight / 2f, ShineText.Style.RED, fade, elapsed)
        graphics.pose().popMatrix()
    }

    private fun stats(result: CaughtExit.Result): List<Stat> = buildList {
        add(Stat("#${result.place}", "Platz von ${result.total}", Palette.GOLD))
        result.survivedSeconds?.let { add(Stat("%d:%02d".format(it / 60, it % 60), "überlebt", Palette.TEXT)) }
        result.points?.let { add(Stat("$it", if (it == 1) "Punkt" else "Punkte", Palette.GOLD)) }
    }

    private fun stats(graphics: GuiGraphicsExtractor, font: Font, centre: Int, top: Int, stats: List<Stat>, fade: Float) {
        val widths = stats.map { maxOf((font.width(it.value) * VALUE_SCALE).toInt(), font.width(it.label)) }
        val column = maxOf(widths.max(), COLUMN_WIDTH)
        var x = centre - (column * stats.size + COLUMN_GAP * (stats.size - 1)) / 2
        for (stat in stats) {
            val middle = x + column / 2f
            graphics.pose().pushMatrix()
            graphics.pose().translate(middle, top.toFloat())
            graphics.pose().scale(VALUE_SCALE, VALUE_SCALE)
            graphics.pose().translate(-font.width(stat.value) / 2f, 0f)
            graphics.text(font, stat.value, 0, 0, Vignette.alpha(stat.colour, fade), true)
            graphics.pose().popMatrix()
            graphics.text(font, stat.label, (middle - font.width(stat.label) / 2f).toInt(), top + LABEL_DROP,
                Vignette.alpha(Palette.LABEL, fade), true)
            x += column + COLUMN_GAP
        }
    }

    private val GIFT: Identifier = HideAndSeek.id("hud/gift")
    private const val HEADLINE = "GEFUNDEN"
    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val GIFT_SIZE = 36
    private const val GIFT_LIFT = 94
    private const val POP_MILLIS = 420f
    private const val POP_SCALE = 0.35f
    private const val HEADLINE_SCALE = 4f
    private const val HEADLINE_LIFT = 50
    private const val RULE_LIFT = 26
    private const val RULE_WIDTH = 120
    private const val SEEKER_LIFT = 18
    private const val STATS_DROP = 0
    private const val VALUE_SCALE = 2f
    private const val LABEL_DROP = 19
    private const val COLUMN_WIDTH = 60
    private const val COLUMN_GAP = 10
}
