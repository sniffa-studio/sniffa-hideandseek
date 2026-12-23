package studio.sniffa.hideandseek.client.ui.hud

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import studio.sniffa.hideandseek.client.ui.theme.Palette
import studio.sniffa.hideandseek.net.payload.round.QuestPayload
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.hypot

object QuestLine {

    private const val STALE_MILLIS = 3_000L
    private const val FADE_MILLIS = 300f
    private const val SEPARATOR = "  ·  "

    private const val GOLD = 0xFFF2C65A.toInt()
    private const val WHITE = 0xFFEAF4FF.toInt()

    private const val ARROW = "\u0000"
    private const val ARROW_WIDTH = 9
    private val ARROW_PIXELS = listOf(
        0 to -3, -1 to -2, 0 to -2, 1 to -2, -2 to -1, -1 to -1, 0 to -1, 1 to -1, 2 to -1,
        0 to 0, 0 to 1, 0 to 2, 0 to 3,
    )

    @Volatile
    private var quest: QuestPayload? = null

    @Volatile
    private var receivedAt = 0L

    @Volatile
    private var shownSince = 0L

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(QuestPayload.TYPE) { payload, _ ->
            if (payload.active && quest == null) shownSince = System.currentTimeMillis()
            quest = if (payload.active) payload else null
            receivedAt = System.currentTimeMillis()
        }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client -> client.execute { quest = null } }
    }

    fun active(): Boolean {
        val current = quest ?: return false
        if (System.currentTimeMillis() - receivedAt > STALE_MILLIS) {
            quest = null
            return false
        }
        return current.active
    }

    fun draw(graphics: GuiGraphicsExtractor, font: Font, centre: Int, top: Int): Int {
        val current = quest ?: return 0
        if (!active()) return 0
        val fade = ((System.currentTimeMillis() - shownSince) / FADE_MILLIS).coerceIn(0f, 1f)

        val parts = mutableListOf<Pair<String, Int>>()
        fun add(text: String, colour: Int) {
            if (text.isEmpty()) return
            if (parts.isNotEmpty()) parts += SEPARATOR to Palette.MUTED
            parts += text to colour
        }
        parts += current.header.uppercase() to GOLD
        parts += " " + current.title to WHITE
        val turn = turn(current)
        if (turn != null) {
            add(ARROW, WHITE)
            parts += distance(current) to WHITE
        }
        add(current.detail, Palette.BRAND)
        if (current.points > 0) add("+" + current.points, GOLD)
        add("%d:%02d".format(current.seconds / 60, current.seconds % 60), WHITE)

        fun width(text: String) = if (text == ARROW) ARROW_WIDTH else font.width(text)
        var x = centre - parts.sumOf { width(it.first) } / 2
        for ((text, colour) in parts) {
            if (text == ARROW && turn != null) {
                arrow(graphics, x + ARROW_WIDTH / 2f, top + font.lineHeight / 2f - 1f, turn, Vignette.alpha(colour, fade), fade)
            } else {
                graphics.text(font, text, x, top, Vignette.alpha(colour, fade), true)
            }
            x += width(text)
        }
        return font.lineHeight
    }

    private fun arrow(graphics: GuiGraphicsExtractor, x: Float, y: Float, turn: Double, colour: Int, fade: Float) {
        for (shadow in listOf(true, false)) {
            graphics.pose().pushMatrix()
            graphics.pose().translate(if (shadow) x + 1f else x, if (shadow) y + 1f else y)
            graphics.pose().rotate(Math.toRadians(turn).toFloat())
            graphics.pose().translate(-0.5f, -0.5f)
            val paint = if (shadow) Vignette.alpha(0xFF000000.toInt(), fade * 0.35f) else colour
            for ((px, py) in ARROW_PIXELS) {
                graphics.fill(px, py, px + 1, py + 1, paint)
            }
            graphics.pose().popMatrix()
        }
    }

    private fun turn(current: QuestPayload): Double? {
        if (!current.hasTarget) return null
        val player = Minecraft.getInstance().player ?: return null
        val towards = Math.toDegrees(atan2(-(current.x - player.x), current.z - player.z))
        return ((towards - player.yRot) % 360 + 540) % 360 - 180
    }

    private fun distance(current: QuestPayload): String {
        val player = Minecraft.getInstance().player ?: return ""
        val metres = floor(hypot(current.x - player.x, current.z - player.z)).toInt()
        val label = if (current.label.isEmpty()) "" else " " + current.label
        return " " + metres + " m" + label
    }
}
