package studio.sniffa.hideandseek.client.cinema.veil

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.world.phys.Vec3
import studio.sniffa.hideandseek.client.ui.hud.Vignette
import studio.sniffa.hideandseek.client.ui.theme.Palette

object WorldVeil {

    private const val DARK = 0xFF050608.toInt()
    private const val LINE = "Die Map lädt"
    private const val ARRIVING_CAP_MILLIS = 4_000L
    private const val RETURNING_CAP_MILLIS = 7_500L
    private const val TRAVEL_CAP_MILLIS = 3_500L
    private const val LEFT_BEHIND = 48.0
    private const val LINE_AFTER_MILLIS = 700L
    private const val LIFT_MILLIS = 450f

    private var openedAt = 0L
    private var liftedAt = 0L
    private var cap = 0L
    private var leaving: Vec3? = null
    private var redraw = false
    private var redrawnAt = 0L

    fun arriving() = open(ARRIVING_CAP_MILLIS, null, false)

    fun returning(from: Vec3?) = open(RETURNING_CAP_MILLIS, from, true)

    fun forget() {
        openedAt = 0L
        liftedAt = 0L
    }

    private fun open(cap: Long, from: Vec3?, redraw: Boolean) {
        this.cap = cap
        this.redraw = redraw
        leaving = from
        redrawnAt = 0L
        liftedAt = 0L
        openedAt = System.currentTimeMillis()
    }

    fun watch(centre: Vec3) {
        if (openedAt == 0L || liftedAt != 0L) return
        val now = System.currentTimeMillis()
        if (now - openedAt > cap || settled(centre, now)) {
            liftedAt = now
        }
    }

    private fun settled(centre: Vec3, now: Long): Boolean {
        val from = leaving
        if (from != null && centre.distanceTo(from) < LEFT_BEHIND && now - openedAt < TRAVEL_CAP_MILLIS) return false
        if (!WorldReady.arrived(centre)) return false
        if (redrawnAt == 0L) {
            redrawnAt = now
            if (redraw) WorldReady.redraw()
            return false
        }
        return WorldReady.built(centre, now - redrawnAt)
    }

    fun draw(graphics: GuiGraphicsExtractor, closing: Float) {
        val now = System.currentTimeMillis()
        val veil = when {
            openedAt == 0L -> 0f
            liftedAt == 0L -> 1f
            else -> 1f - ((now - liftedAt) / LIFT_MILLIS).coerceIn(0f, 1f)
        }
        if (liftedAt != 0L && veil <= 0f) forget()
        val shade = maxOf(veil, closing)
        if (shade <= 0f) return
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), Vignette.alpha(DARK, shade))
        if (openedAt == 0L) return
        val line = ((now - openedAt - LINE_AFTER_MILLIS) / LIFT_MILLIS).coerceIn(0f, 1f) * veil
        if (line <= 0.05f) return
        val font = Minecraft.getInstance().font
        graphics.text(font, LINE, (graphics.guiWidth() - font.width(LINE)) / 2, graphics.guiHeight() * 2 / 3,
            Vignette.alpha(Palette.TEXT, line), false)
    }
}
