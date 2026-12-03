package studio.sniffa.client.ui.hud

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import studio.sniffa.client.ui.theme.Palette
import studio.sniffa.net.payload.QuestPayload
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

object QuestLine {

    private const val STALE_MILLIS = 3_000L
    private const val FADE_MILLIS = 300f
    private const val SEPARATOR = "  ·  "

    private const val GOLD = 0xFFF2C65A.toInt()
    private const val WHITE = 0xFFEAF4FF.toInt()

    private val ARROWS = arrayOf("↑", "↗", "→", "↘", "↓", "↙", "←", "↖")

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
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> quest = null }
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
        way(current)?.let { add(it, WHITE) }
        add(current.detail, Palette.BRAND)
        if (current.points > 0) add("+" + current.points, GOLD)
        add("%d:%02d".format(current.seconds / 60, current.seconds % 60), WHITE)

        var x = centre - parts.sumOf { font.width(it.first) } / 2
        for ((text, colour) in parts) {
            graphics.text(font, text, x, top, Vignette.alpha(colour, fade), true)
            x += font.width(text)
        }
        return font.lineHeight
    }

    private fun way(current: QuestPayload): String? {
        if (!current.hasTarget) return null
        val player = Minecraft.getInstance().player ?: return null
        val dx = current.x - player.x
        val dz = current.z - player.z
        val towards = Math.toDegrees(atan2(-dx, dz))
        val turn = ((towards - player.yRot) % 360 + 540) % 360 - 180
        val slot = Math.floorMod((turn / 45.0).roundToInt(), 8)
        val metres = floor(hypot(dx, dz)).toInt()
        val label = if (current.label.isEmpty()) "" else " " + current.label
        return ARROWS[slot] + " " + metres + " m" + label
    }
}
