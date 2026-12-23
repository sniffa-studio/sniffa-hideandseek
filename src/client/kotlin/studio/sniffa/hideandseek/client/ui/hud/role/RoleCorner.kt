package studio.sniffa.hideandseek.client.ui.hud.role

import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.light.lamp.Lanterns
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHudStyle.GOLD
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHudStyle.ICON
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHudStyle.ICON_GAP
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHudStyle.MARGIN
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHudStyle.POP_MILLIS
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHudStyle.POP_SCALE
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHudStyle.TITLE
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHudStyle.blend
import studio.sniffa.hideandseek.client.ui.hud.role.RoleHudStyle.ease
import studio.sniffa.hideandseek.client.ui.theme.Palette
import kotlin.math.sin

object RoleCorner {

    private val STAR: Identifier = HideAndSeek.id("hud/star")

    private const val HOTBAR_HALF = 91
    private const val ABOVE_HOTBAR = 62
    private const val READY_MILLIS = 2_400f
    private const val MAP_ACTION = "Karte"
    private const val LANTERN = "Laterne"
    private const val LANTERN_ENDING = 10

    private var wasReady = false
    private var readySince = 0L
    private var lastPoints: Int? = null
    private var pointsChangedAt = 0L

    fun reset() {
        wasReady = false
        lastPoints = null
    }

    fun trackPoints(points: Int?, now: Long) {
        if (lastPoints != null && points != lastPoints) {
            pointsChangedAt = now
        }
        lastPoints = points
    }

    fun trackReady(look: RoleLook, now: Long) {
        if (look.ready && !wasReady) readySince = now
        wasReady = look.ready
    }

    fun draw(graphics: GuiGraphicsExtractor, font: Font, look: RoleLook, points: Int?, now: Long) {
        val key = look.key
        val pointsText = points?.toString()
        val burning = Lanterns.secondsLeft()
        val lanternText = if (burning > 0) "%d:%02d".format(burning / 60, burning % 60) else null
        if (key == null && pointsText == null && lanternText == null) return

        val keyText = key?.let { "[" + it.string + "]" }
        val mapText = look.mapKey?.let { "[" + it.string + "]" }
        val hintWidth = maxOf(
            keyText?.let { font.width(look.action) + 4 + font.width(it) } ?: 0,
            mapText?.let { font.width(MAP_ACTION) + 4 + font.width(it) } ?: 0,
            lanternText?.let { font.width(LANTERN) + 4 + font.width(it) } ?: 0,
        )
        val pointsWidth = pointsText?.let { ICON + ICON_GAP + font.width(it) } ?: 0
        val width = maxOf(hintWidth, pointsWidth)
        val lines = (if (lanternText != null) 1 else 0) + (if (keyText != null) 1 else 0) + (if (mapText != null) 1 else 0) + (if (pointsText != null) 1 else 0)
        val height = lines * (font.lineHeight + 3) - 3

        val right = graphics.guiWidth() - MARGIN
        val overHotbar = right - width < graphics.guiWidth() / 2 + HOTBAR_HALF + 4
        var row = graphics.guiHeight() - (if (overHotbar) ABOVE_HOTBAR else MARGIN) - height

        if (lanternText != null) {
            val timeWidth = font.width(lanternText)
            val colour = if (burning <= LANTERN_ENDING) Palette.ERROR else GOLD
            graphics.text(font, lanternText, right - timeWidth, row, colour, true)
            graphics.text(font, LANTERN, right - timeWidth - 4 - font.width(LANTERN), row, Palette.MUTED, true)
            row += font.lineHeight + 3
        }
        if (mapText != null) {
            val mapWidth = font.width(mapText)
            graphics.text(font, mapText, right - mapWidth, row, TITLE, true)
            graphics.text(font, MAP_ACTION, right - mapWidth - 4 - font.width(MAP_ACTION), row, Palette.MUTED, true)
            row += font.lineHeight + 3
        }
        if (keyText != null) {
            hint(graphics, font, keyText, look, right, row, now)
            row += font.lineHeight + 3
        }
        if (pointsText != null) {
            val since = (now - pointsChangedAt).toFloat()
            val pop = 1f - (since / POP_MILLIS).coerceIn(0f, 1f)
            val scale = 1f + POP_SCALE * ease(pop)
            val textWidth = font.width(pointsText)
            val textX = right - textWidth
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, STAR, textX - ICON_GAP - ICON, row - 1, ICON, ICON)
            graphics.pose().pushMatrix()
            graphics.pose().translate(textX + textWidth / 2f, row + font.lineHeight / 2f)
            graphics.pose().scale(scale, scale)
            graphics.text(font, pointsText, -textWidth / 2, -font.lineHeight / 2, GOLD, true)
            graphics.pose().popMatrix()
        }
    }

    private fun hint(graphics: GuiGraphicsExtractor, font: Font, keyText: String, look: RoleLook, right: Int, top: Int, now: Long) {
        val fresh = 1f - ((now - readySince) / READY_MILLIS).coerceIn(0f, 1f)
        val keyColour = when {
            look.ready && fresh > 0f -> blend(TITLE, GOLD, (0.5f + 0.5f * sin(now / 120.0).toFloat()) * fresh)
            look.ready -> TITLE
            else -> Palette.MUTED
        }
        val keyWidth = font.width(keyText)
        graphics.text(font, keyText, right - keyWidth, top, keyColour, true)
        graphics.text(font, look.action, right - keyWidth - 4 - font.width(look.action), top, Palette.MUTED, true)
    }
}
