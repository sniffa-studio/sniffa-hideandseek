package studio.sniffa.hideandseek.client.ui.hud.notice

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.ui.theme.Palette

object ScanReadout {

    private const val HOLD_MILLIS = 2200L
    private const val FADE_MILLIS = 500f

    private const val WAIT_MILLIS = 2600L

    @Volatile
    private var count = 0

    private var range = 0

    @Volatile
    private var startedAt = 0L

    fun show(count: Int, range: Int) {
        this.count = count
        this.range = range
        this.startedAt = System.currentTimeMillis()
    }

    fun forget() {
        startedAt = 0L
    }

    fun install() {
        HudElementRegistry.addLast(HideAndSeek.id("scan_readout")) { graphics, _ ->
            val minecraft = Minecraft.getInstance()
            if (minecraft.gui.hud.isHidden) return@addLast
            if (startedAt == 0L) return@addLast

            val elapsed = System.currentTimeMillis() - startedAt
            if (elapsed < WAIT_MILLIS || elapsed > WAIT_MILLIS + HOLD_MILLIS) return@addLast

            draw(graphics, (elapsed - WAIT_MILLIS).toFloat())
        }
    }

    private fun draw(graphics: GuiGraphicsExtractor, sinceLanded: Float) {
        val fade = ((HOLD_MILLIS - sinceLanded) / FADE_MILLIS).coerceIn(0f, 1f)
        if (fade <= 0f) return

        val font = Minecraft.getInstance().font

        val where = if (range > 0) "in ${if (range == 1) "1 Block" else "$range Blöcken"}" else "in der Nähe"
        val text = when {
            count == 0 -> "Rudolph wittert niemanden $where"
            count == 1 -> "Rudolph wittert 1 Verstecker $where"
            else -> "Rudolph wittert $count Verstecker $where"
        }
        val colour = if (count == 0) Palette.MUTED else Palette.TEXT

        val x = (graphics.guiWidth() - font.width(text)) / 2
        val y = graphics.guiHeight() - 84

        graphics.text(font, text, x, y, alpha(colour, fade), true)
    }

    private fun alpha(argb: Int, amount: Float): Int {
        val a = (((argb ushr 24) and 0xFF) * amount.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
        return (a shl 24) or (argb and 0xFFFFFF)
    }
}
