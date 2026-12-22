package studio.sniffa.hideandseek.client.ui.exit

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.screens.ConfirmLinkScreen
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.TitleScreen
import net.minecraft.network.chat.Component
import net.minecraft.util.Util
import studio.sniffa.hideandseek.client.ui.hud.Vignette
import studio.sniffa.hideandseek.client.ui.title.winter.GiftButtons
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

    private lateinit var watch: Button
    private lateinit var menu: Button

    override fun init() {
        val top = height / 2 + BUTTONS_DROP
        watch = addRenderableWidget(
            Button.builder(Component.literal("Live zuschauen")) { ConfirmLinkScreen.confirmLinkNow(this, WATCH, true) }
                .bounds(width / 2 - BUTTON_WIDTH / 2, top, BUTTON_WIDTH, BUTTON_HEIGHT)
                .build()
        )
        menu = addRenderableWidget(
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
        CaughtCard.draw(graphics, font, width / 2, height / 2, result, fade, elapsed)
        super.extractRenderState(graphics, mouseX, mouseY, delta)
        GiftButtons.draw(graphics, listOf(watch, menu), { it === watch }, Util.getMillis())
    }

    private companion object {
        const val WATCH = "https://sniffa.studio/zuschauen"


        const val SHADE = 0xFF0B1530.toInt()
        const val SNOW = 0xFFF4F8FF.toInt()

        const val FLAKES = 120
        const val FALL_PER_SECOND = 0.08f
        const val FADE_MILLIS = 300f


        const val BUTTONS_DROP = 48
        const val BUTTON_WIDTH = 200
        const val BUTTON_HEIGHT = 24
        const val BUTTON_GAP = 8
    }
}
