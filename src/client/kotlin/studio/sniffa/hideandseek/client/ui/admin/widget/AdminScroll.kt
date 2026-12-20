package studio.sniffa.hideandseek.client.ui.admin.widget

import net.minecraft.client.gui.GuiGraphicsExtractor
import studio.sniffa.hideandseek.client.ui.hud.Vignette
import studio.sniffa.hideandseek.client.ui.theme.Palette
import kotlin.math.max

class AdminScroll {

    var offset = 0
    var limit = 0
        private set

    fun fit(total: Int, visible: Int) {
        limit = max(0, total - visible)
        offset = offset.coerceIn(0, limit)
    }

    fun wheel(amount: Double): Boolean {
        if (amount != 0.0 && limit > 0) {
            offset = (offset - amount.toInt().coerceIn(-1, 1)).coerceIn(0, limit)
            return true
        }
        return false
    }

    fun drawBar(graphics: GuiGraphicsExtractor, right: Int, top: Int, bottom: Int, visible: Int, total: Int, appear: Float) {
        if (limit <= 0) return
        val track = bottom - top
        val thumb = max(12, track * visible / total)
        val at = top + (track - thumb) * offset / limit
        graphics.fill(right + 3, at, right + 5, at + thumb, Vignette.alpha(Palette.DETAIL, appear * 0.6f))
    }
}
