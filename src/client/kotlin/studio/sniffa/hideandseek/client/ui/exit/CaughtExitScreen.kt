package studio.sniffa.hideandseek.client.ui.exit

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.screens.ConfirmLinkScreen
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.TitleScreen
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.ui.hud.Vignette
import studio.sniffa.hideandseek.client.ui.text.ShineText
import studio.sniffa.hideandseek.client.ui.theme.Palette
import kotlin.math.sin
import kotlin.random.Random

class CaughtExitScreen(private val result: CaughtExit.Result) : Screen(Component.literal("Gefunden")) {

    private class Flake(val x: Float, val y: Float, val size: Int, val speed: Float, val sway: Float, val alpha: Float)

    private val openedAt = System.currentTimeMillis()
    private val flakes = Random(openedAt).let { random ->
        List(FLAKES) {
            Flake(random.nextFloat(), random.nextFloat(), 1 + random.nextInt(2), 0.6f + random.nextFloat() * 0.8f,
                random.nextFloat() * 6.28f, 0.35f + random.nextFloat() * 0.65f)
        }
    }

    override fun init() {
        val top = height / 2 + BUTTONS_DROP
        addRenderableWidget(
            Button.builder(Component.literal("Live zuschauen")) { ConfirmLinkScreen.confirmLinkNow(this, WATCH, true) }
                .bounds(width / 2 - BUTTON_WIDTH / 2, top, BUTTON_WIDTH, BUTTON_HEIGHT)
                .build()
        )
        addRenderableWidget(
            Button.builder(Component.literal("Hauptmenü")) { onClose() }
                .bounds(width / 2 - BUTTON_WIDTH / 2, top + BUTTON_HEIGHT + BUTTON_GAP, BUTTON_WIDTH, BUTTON_HEIGHT)
                .build()
        )
    }

    override fun onClose() {
        Minecraft.getInstance().gui.setScreen(TitleScreen())
    }

    override fun isPauseScreen(): Boolean = false

    override fun extractBackground(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        graphics.fill(0, 0, width, height, SHADE)
        val seconds = (System.currentTimeMillis() - openedAt) / 1000f
        for (flake in flakes) {
            val y = ((flake.y + seconds * FALL_PER_SECOND * flake.speed) % 1f) * height
            val x = flake.x * width + sin(seconds * 1.4f + flake.sway) * 6f
            graphics.fill(x.toInt(), y.toInt(), x.toInt() + flake.size, y.toInt() + flake.size, Vignette.alpha(SNOW, flake.alpha))
        }
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        val elapsed = System.currentTimeMillis() - openedAt
        val fade = (elapsed / FADE_MILLIS).coerceIn(0f, 1f)
        val centre = width / 2
        val middle = height / 2

        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, GIFT, centre - GIFT_SIZE / 2, middle - GIFT_LIFT - GIFT_SIZE / 2,
            GIFT_SIZE, GIFT_SIZE, Vignette.alpha(0xFFFFFFFF.toInt(), fade))

        val headline = "GEFUNDEN"
        graphics.pose().pushMatrix()
        graphics.pose().translate(centre.toFloat(), middle - HEADLINE_LIFT.toFloat())
        graphics.pose().scale(HEADLINE_SCALE, HEADLINE_SCALE)
        ShineText.draw(graphics, font, headline, -font.width(headline) / 2f, -font.lineHeight / 2f, ShineText.Style.RED, fade, elapsed)
        graphics.pose().popMatrix()

        val ruleY = middle - RULE_LIFT
        graphics.fill(centre - RULE_WIDTH / 2, ruleY, centre + RULE_WIDTH / 2, ruleY + 1, Vignette.alpha(GOLD, fade))
        graphics.fill(centre - 2, ruleY - 2, centre + 2, ruleY + 3, Vignette.alpha(GOLD, fade))

        var y = ruleY + DETAIL_GAP
        line(graphics, y, fade, listOf(
            "von " to Palette.TEXT,
            result.seeker to RED,
            "  ·  Platz #${result.place} von ${result.total}" to GOLD,
        ))
        y += font.lineHeight + LINE_GAP

        val parts = mutableListOf<Pair<String, Int>>()
        result.survivedSeconds?.let {
            parts += "%d:%02d".format(it / 60, it % 60) to Palette.TEXT
            parts += " überlebt" to Palette.MUTED
        }
        result.points?.let {
            if (parts.isNotEmpty()) parts += "   ·   " to Palette.MUTED
            parts += "$it" to GOLD
            parts += (if (it == 1) " Punkt" else " Punkte") to Palette.MUTED
        }
        if (parts.isNotEmpty()) line(graphics, y, fade, parts)

        super.extractRenderState(graphics, mouseX, mouseY, delta)
    }

    private fun line(graphics: GuiGraphicsExtractor, y: Int, fade: Float, parts: List<Pair<String, Int>>) {
        var x = (width - parts.sumOf { font.width(it.first) }) / 2
        for ((text, colour) in parts) {
            graphics.text(font, text, x, y, Vignette.alpha(colour, fade), true)
            x += font.width(text)
        }
    }

    private companion object {
        const val WATCH = "https://sniffa.studio/zuschauen"

        val GIFT: Identifier = HideAndSeek.id("hud/gift")

        const val SHADE = 0xFF0B1530.toInt()
        const val RED = 0xFFE8394A.toInt()
        const val GOLD = 0xFFF2C65A.toInt()
        const val SNOW = 0xFFF4F8FF.toInt()

        const val FLAKES = 120
        const val FALL_PER_SECOND = 0.08f
        const val FADE_MILLIS = 300f

        const val GIFT_SIZE = 36
        const val GIFT_LIFT = 92
        const val HEADLINE_SCALE = 4f
        const val HEADLINE_LIFT = 44
        const val RULE_LIFT = 18
        const val RULE_WIDTH = 120
        const val DETAIL_GAP = 12
        const val LINE_GAP = 6

        const val BUTTONS_DROP = 34
        const val BUTTON_WIDTH = 200
        const val BUTTON_HEIGHT = 20
        const val BUTTON_GAP = 4
    }
}
