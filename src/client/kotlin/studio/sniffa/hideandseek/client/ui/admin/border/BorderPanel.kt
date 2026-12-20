package studio.sniffa.hideandseek.client.ui.admin.border

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import studio.sniffa.hideandseek.client.border.BorderZone
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.CHIP
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.TILE
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.TILE_HOVER
import studio.sniffa.hideandseek.client.ui.admin.widget.HitAreas
import studio.sniffa.hideandseek.client.ui.hud.Vignette
import studio.sniffa.hideandseek.client.ui.theme.Palette
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

class BorderPanel(
    private val hits: HitAreas,
    private val runCommand: (command: String, label: String, closes: Boolean) -> Unit,
) {

    private class Pace(val label: String, val seconds: Int)

    fun draw(
        graphics: GuiGraphicsExtractor, font: Font, left: Int, top: Int, right: Int, bottom: Int, mouseX: Int, mouseY: Int, appear: Float,
    ) {
        val ring = BorderZone.current()
        var y = status(graphics, font, ring, left, top, right, appear)
        y += GAP
        y = paces(graphics, font, left, y, right, mouseX, mouseY, appear)
        y += GAP
        label(graphics, font, "Schrumpfen auf", left, y, appear)
        y += font.lineHeight + 4
        val pace = PACES[chosenPace]
        y = tiles(graphics, font, STEPS.map { radius ->
            Tile("$radius", if (pace.seconds == 0) "sofort" else "in ${pace.label}", ring != null && radius >= (ring.radius).roundToInt()) {
                runCommand("hsborder set $radius ${pace.seconds}", "Border → $radius", false)
            }
        }, left, y, right, bottom, mouseX, mouseY, appear)
        y += GAP
        val target = BorderZone.target()?.roundToInt()
        tiles(graphics, font, listOfNotNull(
            target?.let { Tile("−$NUDGE", "auf ${max(MIN_RADIUS, it - NUDGE)}", false) {
                runCommand("hsborder set ${max(MIN_RADIUS, it - NUDGE)} ${pace.seconds}", "Border → ${max(MIN_RADIUS, it - NUDGE)}", false)
            } },
            target?.let { Tile("+$NUDGE", "auf ${it + NUDGE}", false) {
                runCommand("hsborder set ${it + NUDGE} ${pace.seconds}", "Border → ${it + NUDGE}", false)
            } },
            ring?.let { Tile("Anhalten", "bleibt bei ${it.radius.roundToInt()}", false) {
                runCommand("hsborder set ${it.radius.roundToInt()} 0", "Border angehalten", false)
            } },
            ring?.let { Tile("Mitte hier", "Radius bleibt", false) {
                runCommand("hsborder here ${it.radius.roundToInt()}", "Mitte bei dir", false)
            } },
            Tile("Border aus", "keine Grenze", false, danger = true) { runCommand("hsborder off", "Border aus", false) },
        ), left, y, right, bottom, mouseX, mouseY, appear)
    }

    private fun status(
        graphics: GuiGraphicsExtractor, font: Font, ring: BorderZone.Ring?, left: Int, top: Int, right: Int, appear: Float,
    ): Int {
        val bottom = top + STATUS_HEIGHT
        graphics.fill(left, top, right, bottom, Vignette.alpha(TILE, appear))
        val x = left + 8
        if (ring == null) {
            graphics.text(font, "Keine Border", x, top + 8, Vignette.alpha(Palette.TEXT, appear), false)
            graphics.text(font, "Startet mit der Runde oder mit Mitte hier.", x, top + 10 + font.lineHeight,
                Vignette.alpha(Palette.DETAIL, appear), false)
            return bottom
        }
        val radius = ring.radius.roundToInt()
        val target = BorderZone.target()?.roundToInt() ?: radius
        val motion = BorderZone.motion()
        val (state, colour) = when (motion) {
            BorderZone.Motion.SHRINKING -> "schrumpft auf $target · noch ${clock(BorderZone.millisLeft())}" to Palette.ERROR
            BorderZone.Motion.GROWING -> "wächst auf $target · noch ${clock(BorderZone.millisLeft())}" to Palette.BRAND
            BorderZone.Motion.STATIONARY -> "steht" to Palette.MUTED
        }
        val title = "Radius $radius"
        graphics.pose().pushMatrix()
        graphics.pose().translate(x.toFloat(), (top + 7).toFloat())
        graphics.pose().scale(TITLE_SCALE, TITLE_SCALE)
        graphics.text(font, title, 0, 0, Vignette.alpha(Palette.TEXT, appear), false)
        graphics.pose().popMatrix()
        graphics.text(font, state, x + (font.width(title) * TITLE_SCALE).toInt() + 10, top + 10, Vignette.alpha(colour, appear), false)

        val barTop = top + 26
        val barLeft = x
        val barRight = right - 8
        val scale = max(BAR_MAX, max(ring.radius, target.toDouble()))
        graphics.fill(barLeft, barTop, barRight, barTop + BAR_HEIGHT, Vignette.alpha(CHIP, appear))
        val now = barLeft + ((barRight - barLeft) * (ring.radius / scale)).toInt()
        graphics.fill(barLeft, barTop, now, barTop + BAR_HEIGHT, Vignette.alpha(if (motion == BorderZone.Motion.SHRINKING) Palette.ERROR else Palette.BRAND, appear))
        if (target != radius) {
            val mark = barLeft + ((barRight - barLeft) * (target / scale)).toInt()
            graphics.fill(mark, barTop - 2, mark + 1, barTop + BAR_HEIGHT + 2, Vignette.alpha(Palette.TEXT, appear))
        }

        val player = Minecraft.getInstance().player
        val where = if (player == null) "" else {
            val fromCentre = hypot(player.x - ring.centerX, player.z - ring.centerZ)
            val toEdge = (ring.radius - fromCentre).roundToInt()
            if (toEdge >= 0) "Du: $toEdge bis zum Rand" else "Du: ${-toEdge} draußen"
        }
        val info = "Mitte ${ring.centerX.roundToInt()} / ${ring.centerZ.roundToInt()}" + if (where.isEmpty()) "" else "   ·   $where"
        graphics.text(font, info, x, barTop + BAR_HEIGHT + 5, Vignette.alpha(Palette.DETAIL, appear), false)
        return bottom
    }

    private fun paces(
        graphics: GuiGraphicsExtractor, font: Font, left: Int, top: Int, right: Int, mouseX: Int, mouseY: Int, appear: Float,
    ): Int {
        label(graphics, font, "Dauer", left, top + (CHIP_HEIGHT - font.lineHeight) / 2 + 1, appear)
        var x = left + font.width("Dauer") + 10
        PACES.forEachIndexed { index, pace ->
            val width = font.width(pace.label) + 14
            val chosen = index == chosenPace
            val hovered = mouseX in x until x + width && mouseY in top until top + CHIP_HEIGHT
            val fill = when {
                chosen -> Palette.BRAND
                hovered -> TILE_HOVER
                else -> TILE
            }
            graphics.fill(x, top, x + width, top + CHIP_HEIGHT, Vignette.alpha(fill, appear))
            graphics.text(font, pace.label, x + 7, top + (CHIP_HEIGHT - font.lineHeight) / 2 + 1,
                Vignette.alpha(if (chosen) CHOSEN_TEXT else Palette.LABEL, appear), false)
            hits.add(x, top, x + width, top + CHIP_HEIGHT) { chosenPace = index }
            x += width + 4
            if (x > right) return@forEachIndexed
        }
        return top + CHIP_HEIGHT
    }

    private class Tile(val title: String, val detail: String, val growing: Boolean, val danger: Boolean = false, val run: () -> Unit)

    private fun tiles(
        graphics: GuiGraphicsExtractor, font: Font, tiles: List<Tile>, left: Int, top: Int, right: Int, bottom: Int,
        mouseX: Int, mouseY: Int, appear: Float,
    ): Int {
        val columns = if (tiles.size > 4) 5 else tiles.size.coerceAtLeast(1)
        val perRow = columns
        val width = (right - left - TILE_GAP * (perRow - 1)) / perRow
        var y = top
        tiles.chunked(perRow).forEach { row ->
            row.forEachIndexed { index, tile ->
                val x0 = left + index * (width + TILE_GAP)
                val x1 = x0 + width
                val y1 = y + TILE_HEIGHT
                if (y1 > bottom) return y
                val hovered = mouseX in x0 until x1 && mouseY in y until y1
                graphics.fill(x0, y, x1, y1, Vignette.alpha(if (hovered) TILE_HOVER else TILE, appear))
                if (hovered) graphics.fill(x0, y, x0 + 2, y1, Vignette.alpha(if (tile.danger) Palette.ERROR else Palette.BRAND, appear))
                val titleColour = when {
                    tile.danger -> Palette.ERROR
                    tile.growing -> Palette.DETAIL
                    else -> Palette.TEXT
                }
                graphics.text(font, tile.title, x0 + 7, y + 4, Vignette.alpha(titleColour, appear), false)
                graphics.text(font, fit(font, tile.detail, width - 12), x0 + 7, y + 5 + font.lineHeight,
                    Vignette.alpha(Palette.DETAIL, appear), false)
                hits.add(x0, y, x1, y1) { tile.run() }
            }
            y += TILE_HEIGHT + TILE_GAP
        }
        return y - TILE_GAP
    }

    private fun label(graphics: GuiGraphicsExtractor, font: Font, text: String, x: Int, y: Int, appear: Float) {
        graphics.text(font, text, x, y, Vignette.alpha(Palette.MUTED, appear), false)
    }

    private fun fit(font: Font, text: String, room: Int): String {
        if (font.width(text) <= room) return text
        var cut = text
        while (cut.isNotEmpty() && font.width("$cut…") > room) cut = cut.dropLast(1)
        return "$cut…"
    }

    private fun clock(millis: Long): String {
        val seconds = ((millis + 999) / 1000).toInt()
        return "%d:%02d".format(seconds / 60, seconds % 60)
    }

    private companion object {
        val PACES = listOf(Pace("sofort", 0), Pace("30 s", 30), Pace("1 Min", 60), Pace("2 Min", 120), Pace("5 Min", 300))
        val STEPS = listOf(450, 350, 250, 150, 80)
        var chosenPace = 2
        const val NUDGE = 50
        const val MIN_RADIUS = 10
        const val STATUS_HEIGHT = 50
        const val GAP = 9
        const val CHIP_HEIGHT = 14
        const val TILE_HEIGHT = 26
        const val TILE_GAP = 4
        const val BAR_HEIGHT = 4
        const val BAR_MAX = 600.0
        const val TITLE_SCALE = 1.5f
        const val CHOSEN_TEXT = 0xFF0F1218.toInt()
    }
}
