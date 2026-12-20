package studio.sniffa.hideandseek.client.ui.admin.widget

import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import studio.sniffa.hideandseek.client.ui.admin.AdminActions
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.PAD
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.THREE_COLUMNS_FROM
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.TILE
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.TILE_GAP
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.TILE_HEIGHT
import studio.sniffa.hideandseek.client.ui.admin.AdminStyle.TILE_HOVER
import studio.sniffa.hideandseek.client.ui.hud.Vignette
import studio.sniffa.hideandseek.client.ui.theme.Palette
import kotlin.math.max
import kotlin.math.min

class ActionGrid(
    private val hits: HitAreas,
    private val scroll: AdminScroll,
    private val onAction: (AdminActions.Action) -> Unit,
) {

    fun draw(
        graphics: GuiGraphicsExtractor, font: Font, section: AdminActions.Section, left: Int, top: Int, right: Int, bottom: Int,
        mouseX: Int, mouseY: Int, appear: Float,
    ) {
        graphics.text(font, section.title, left, top, Vignette.alpha(Palette.TEXT, appear), false)
        graphics.text(font, section.hint, left, top + font.lineHeight + 3, Vignette.alpha(Palette.MUTED, appear), false)
        val gridTop = top + font.lineHeight * 2 + 10
        val gridBottom = bottom - PAD / 2
        val columns = if (right - left >= THREE_COLUMNS_FROM) 3 else 2
        val tileWidth = (right - left - TILE_GAP * (columns - 1)) / columns
        val rowCount = (section.actions.size + columns - 1) / columns
        val visibleRows = max(1, (gridBottom - gridTop + TILE_GAP) / (TILE_HEIGHT + TILE_GAP))
        scroll.fit(rowCount, visibleRows)
        graphics.enableScissor(left, gridTop, right, gridBottom)
        section.actions.forEachIndexed { index, action ->
            val row = index / columns - scroll.offset
            if (row < 0 || row > visibleRows) return@forEachIndexed
            val x0 = left + (index % columns) * (tileWidth + TILE_GAP)
            val y0 = gridTop + row * (TILE_HEIGHT + TILE_GAP)
            tile(graphics, font, action, x0, y0, x0 + tileWidth, y0 + TILE_HEIGHT, mouseX, mouseY, appear, gridBottom)
        }
        graphics.disableScissor()
        scroll.drawBar(graphics, right, gridTop, gridBottom, visibleRows, rowCount, appear)
    }

    private fun tile(
        graphics: GuiGraphicsExtractor, font: Font, action: AdminActions.Action, x0: Int, y0: Int, x1: Int, y1: Int,
        mouseX: Int, mouseY: Int, appear: Float, bottom: Int,
    ) {
        val hovered = mouseX in x0 until x1 && mouseY in y0 until y1 && mouseY < bottom
        val accent = if (action.danger) Palette.ERROR else Palette.ACCENT
        graphics.fill(x0, y0, x1, y1, Vignette.alpha(if (hovered) TILE_HOVER else TILE, appear))
        if (hovered) graphics.fill(x0, y0, x0 + 2, y1, Vignette.alpha(accent, appear))
        val titleColour = if (action.danger) Palette.ERROR else Palette.TEXT
        val textLeft = x0 + 8
        val title = fit(font, action.title, x1 - textLeft - 6)
        if (action.detail.isEmpty()) {
            graphics.text(font, title, textLeft, y0 + (TILE_HEIGHT - font.lineHeight) / 2 + 1, Vignette.alpha(titleColour, appear), false)
        } else {
            graphics.text(font, title, textLeft, y0 + 6, Vignette.alpha(titleColour, appear), false)
            graphics.text(font, fit(font, action.detail, x1 - textLeft - 6), textLeft, y0 + 7 + font.lineHeight,
                Vignette.alpha(Palette.DETAIL, appear), false)
        }
        hits.add(x0, y0, x1, min(y1, bottom)) { onAction(action) }
    }

    private fun fit(font: Font, text: String, room: Int): String {
        if (font.width(text) <= room) return text
        var cut = text
        while (cut.isNotEmpty() && font.width("$cut…") > room) cut = cut.dropLast(1)
        return "$cut…"
    }
}
