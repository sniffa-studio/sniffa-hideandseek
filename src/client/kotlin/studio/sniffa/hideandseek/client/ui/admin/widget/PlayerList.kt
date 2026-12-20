package studio.sniffa.hideandseek.client.ui.admin.widget

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.world.level.GameType
import studio.sniffa.hideandseek.client.state.RoundState
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.CHIP
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.CHIP_TEXT_HOVER
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.ROW_HEIGHT
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.TILE
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.TILE_HOVER
import studio.sniffa.hideandseek.client.ui.hud.Vignette
import studio.sniffa.hideandseek.client.ui.theme.Palette
import kotlin.math.max

class PlayerList(
    private val hits: HitAreas,
    private val scroll: AdminScroll,
    private val runCommand: (command: String, label: String, closes: Boolean) -> Unit,
) {

    private class Row(val name: String, val spectating: Boolean)

    fun draw(
        graphics: GuiGraphicsExtractor, font: Font, left: Int, top: Int, right: Int, bottom: Int, mouseX: Int, mouseY: Int, appear: Float,
    ) {
        graphics.text(font, "Spieler", left, top, Vignette.alpha(Palette.TEXT, appear), false)
        val running = RoundState.phase == RoundState.Phase.HIDING || RoundState.phase == RoundState.Phase.HUNT
        graphics.text(font, if (running) "Dazuholen macht ihn sofort zum Sucher." else "Sucher startet die Runde.",
            left, top + font.lineHeight + 3, Vignette.alpha(Palette.MUTED, appear), false)
        val listTop = top + font.lineHeight * 2 + 10
        val rows = rows()
        val visible = max(1, (bottom - listTop) / (ROW_HEIGHT + 1))
        scroll.fit(rows.size, visible)
        graphics.enableScissor(left, listTop, right, bottom)
        rows.drop(scroll.offset).take(visible + 1).forEachIndexed { index, row ->
            val y0 = listTop + index * (ROW_HEIGHT + 1)
            val y1 = y0 + ROW_HEIGHT
            val hovered = mouseX in left until right && mouseY in y0 until y1 && mouseY < bottom
            graphics.fill(left, y0, right, y1, Vignette.alpha(if (hovered) TILE_HOVER else TILE, appear))
            val textY = y0 + (ROW_HEIGHT - font.lineHeight) / 2 + 1
            graphics.text(font, row.name, left + 8, textY, Vignette.alpha(if (row.spectating) Palette.DETAIL else Palette.TEXT, appear), false)
            if (row.spectating) {
                graphics.text(font, "zuschauer", left + 14 + font.width(row.name), textY, Vignette.alpha(Palette.MUTED, appear), false)
            }
            var x1 = right - 4
            x1 = if (running) {
                chip(graphics, font, "Dazuholen", x1, y0, mouseX, mouseY, appear, Palette.ACCENT, bottom) {
                    runCommand("hsround seeker ${row.name}", "${row.name} sucht jetzt mit", false)
                } - 4
            } else {
                chip(graphics, font, "Sucher", x1, y0, mouseX, mouseY, appear, Palette.ACCENT, bottom) {
                    runCommand("hsround start ${row.name}", "Runde mit ${row.name} als Sucher", true)
                } - 4
            }
            chip(graphics, font, "TP", x1, y0, mouseX, mouseY, appear, Palette.LABEL, bottom) {
                runCommand("tp ${row.name}", "Zu ${row.name}", true)
            }
        }
        graphics.disableScissor()
        scroll.drawBar(graphics, right, listTop, bottom, visible, rows.size, appear)
    }

    private fun chip(
        graphics: GuiGraphicsExtractor, font: Font, label: String, right: Int, top: Int, mouseX: Int, mouseY: Int, appear: Float, colour: Int,
        bottom: Int, run: () -> Unit,
    ): Int {
        val width = font.width(label) + 12
        val x0 = right - width
        val y0 = top + 3
        val y1 = top + ROW_HEIGHT - 3
        val hovered = mouseX in x0 until right && mouseY in y0 until y1 && mouseY < bottom
        graphics.fill(x0, y0, right, y1, Vignette.alpha(if (hovered) colour else CHIP, appear))
        graphics.text(font, label, x0 + 6, y0 + (y1 - y0 - font.lineHeight) / 2 + 1,
            Vignette.alpha(if (hovered) CHIP_TEXT_HOVER else colour, appear), false)
        if (y1 <= bottom) hits.add(x0, y0, right, y1, run)
        return x0
    }

    private fun rows(): List<Row> {
        val infos = Minecraft.getInstance().connection?.onlinePlayers ?: return emptyList()
        return infos.map { Row(it.profile.name(), it.gameMode == GameType.SPECTATOR) }
            .sortedWith(compareBy<Row> { it.spectating }.thenBy { it.name.lowercase() })
    }
}
