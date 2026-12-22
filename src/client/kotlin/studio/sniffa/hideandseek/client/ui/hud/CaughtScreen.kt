package studio.sniffa.hideandseek.client.ui.hud

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.ui.exit.CaughtCard
import studio.sniffa.hideandseek.client.ui.exit.CaughtExit
import studio.sniffa.hideandseek.net.payload.round.player.CaughtPayload
import kotlin.math.sin
import kotlin.random.Random

object CaughtScreen {

    private const val FADE_MILLIS = 250f
    private const val SHOW_MILLIS = 5000L

    private const val SHADE = 0xD80B1530.toInt()
    private const val SNOW = 0xFFF4F8FF.toInt()

    private const val FLAKES = 90
    private const val FALL_PER_SECOND = 0.12f

    private class Flake(val x: Float, val y: Float, val size: Int, val speed: Float, val sway: Float, val alpha: Float)

    private var flakes: List<Flake> = emptyList()

    private const val CARD_DROP = 24

    @Volatile
    private var caught: CaughtPayload? = null

    @Volatile
    private var startedAt = 0L

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(CaughtPayload.TYPE) { payload, _ ->
            caught = payload
            CaughtExit.remember(payload)
            startedAt = System.currentTimeMillis()
            val random = Random(startedAt)
            flakes = List(FLAKES) {
                Flake(random.nextFloat(), random.nextFloat(), 1 + random.nextInt(2), 0.6f + random.nextFloat() * 0.8f,
                    random.nextFloat() * 6.28f, 0.35f + random.nextFloat() * 0.65f)
            }
        }

        ClientPlayConnectionEvents.DISCONNECT.register { _, client -> client.execute { caught = null } }

        HudElementRegistry.addLast(HideAndSeek.id("caught_screen")) { graphics, _ ->
            val shown = caught ?: return@addLast

            val elapsed = System.currentTimeMillis() - startedAt
            if (elapsed > SHOW_MILLIS) {
                caught = null
                return@addLast
            }

            draw(graphics, shown, (elapsed / FADE_MILLIS).coerceIn(0f, 1f), elapsed)
        }
    }

    private fun draw(graphics: GuiGraphicsExtractor, shown: CaughtPayload, fade: Float, elapsed: Long) {
        val font = Minecraft.getInstance().font
        val width = graphics.guiWidth()
        val height = graphics.guiHeight()

        graphics.fill(0, 0, width, height, Vignette.alpha(SHADE, fade))

        val seconds = elapsed / 1000f
        for (flake in flakes) {
            val y = ((flake.y + seconds * FALL_PER_SECOND * flake.speed) % 1f) * height
            val x = flake.x * width + sin(seconds * 1.4f + flake.sway) * 6f
            graphics.fill(x.toInt(), y.toInt(), x.toInt() + flake.size, y.toInt() + flake.size, Vignette.alpha(SNOW, fade * flake.alpha))
        }

        val result = CaughtExit.Result(shown.seeker, shown.place, shown.total, survivedSeconds = null, points = null)
        CaughtCard.draw(graphics, font, width / 2, height / 2 + CARD_DROP, result, fade, elapsed)
    }
}
