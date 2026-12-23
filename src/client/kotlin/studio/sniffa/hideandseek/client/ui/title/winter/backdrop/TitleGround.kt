package studio.sniffa.hideandseek.client.ui.title.winter.backdrop

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.resources.Identifier
import net.minecraft.util.Util
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.BULBS
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.argb
import kotlin.math.sin

object TitleGround {

    private val DRIFT: Identifier = HideAndSeek.id("textures/ui/xmas/snowdrift.png")
    private val TREE: Identifier = HideAndSeek.id("textures/ui/xmas/tree.png")
    private val GIFTS: Identifier = HideAndSeek.id("textures/ui/xmas/gifts.png")

    private const val DRIFT_W = 64
    private const val DRIFT_H = 18
    private const val TREE_W = 46
    private const val TREE_H = 58
    private const val GIFTS_W = 56
    private const val GIFTS_H = 30

    private val TREE_LIGHTS = arrayOf(
        intArrayOf(22, 15), intArrayOf(15, 22), intArrayOf(30, 23), intArrayOf(11, 31),
        intArrayOf(35, 32), intArrayOf(23, 37), intArrayOf(7, 41), intArrayOf(39, 42),
        intArrayOf(17, 47), intArrayOf(31, 48), intArrayOf(4, 50), intArrayOf(42, 50),
    )

    fun draw(graphics: GuiGraphicsExtractor, width: Int, height: Int) {
        val tileW = DRIFT_W * 2
        val tileH = DRIFT_H * 2
        val top = height - tileH + 6
        var x = 0
        while (x < width) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, DRIFT, x, top, 0f, 0f, tileW, tileH,
                DRIFT_W, DRIFT_H, DRIFT_W, DRIFT_H)
            x += tileW
        }
        val margin = (width - 240) / 2
        if (margin < TREE_W * 3 / 2 + 12) {
            return
        }
        val treeW = TREE_W * 3 / 2
        val treeH = TREE_H * 3 / 2
        val treeX = 10
        val treeY = height - treeH - 8
        graphics.blit(RenderPipelines.GUI_TEXTURED, TREE, treeX, treeY, 0f, 0f, treeW, treeH,
            TREE_W, TREE_H, TREE_W, TREE_H)
        graphics.blit(RenderPipelines.GUI_TEXTURED, GIFTS, treeX + treeW - 16, height - GIFTS_H - 6, 0f, 0f,
            GIFTS_W, GIFTS_H, GIFTS_W, GIFTS_H, GIFTS_W, GIFTS_H)
        val now = Util.getMillis()
        TREE_LIGHTS.forEachIndexed { i, (lx, ly) ->
            val phase = sin(now / 520.0 + i * 2.1)
            if (phase > -0.2) {
                val px = treeX + lx * 3 / 2
                val py = treeY + ly * 3 / 2
                val colour = BULBS[i % BULBS.size]
                graphics.fill(px - 1, py - 1, px + 3, py + 3, argb((30 + 40 * phase).toInt(), colour))
                graphics.fill(px, py, px + 2, py + 2, argb(0xFF, colour))
            }
        }
        val glow = 0.5 + 0.5 * sin(now / 380.0)
        val starX = treeX + treeW / 2
        val starY = treeY + 6
        val ray = 4 + (4 * glow).toInt()
        val shine = argb((90 + 120 * glow).toInt(), 0xFFE07A)
        graphics.fill(starX - 6 - ray, starY, starX - 5, starY + 1, shine)
        graphics.fill(starX + 6, starY, starX + 7 + ray, starY + 1, shine)
        graphics.fill(starX, starY - 6 - ray, starX + 1, starY - 5, shine)
        graphics.fill(starX, starY + 6, starX + 1, starY + 7 + ray / 2, shine)
    }
}
