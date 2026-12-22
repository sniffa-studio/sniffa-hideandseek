package studio.sniffa.hideandseek.client.ui.title.winter

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.network.chat.contents.TranslatableContents
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.hash
import kotlin.math.abs
import kotlin.math.sin

object GiftButtons {

    private const val GIFT_MIN_WIDTH = 60

    private const val PRIMARY_KEY = "menu.hideandseek.join_event"

    private const val RIBBON_INSET = 16
    private const val RIBBON_WIDTH = 5
    private const val BOW_RISE = 7
    private const val BOW_HOP = 2
    private const val BOW_HOP_MILLIS = 120.0

    private const val FLECK_SPACING = 22
    private const val FLECK_SKIP = 3
    private const val FLECK_EDGE = 9

    private const val HEAP_WIDTH = 11
    private const val HEAP_RISE = 3
    private const val HANG_WIDTH = 9
    private const val HANG_DROP = 3
    private const val SNOW_DEPTH = 2
    private const val ICICLE_EVERY = 4
    private const val ICICLE_MIN_HEIGHT = 24

    private val BOW = listOf(
        "..ooo.......ooo..",
        ".olllo.....olllo.",
        "olmmmmooooommmmlo",
        "omddmmolhlommddmo",
        ".ommmmomlmommmmo.",
        "..oooodmmmdoooo..",
        "...omloooooolmo..",
        "..omdo.....odmo..",
        "..ooo.......ooo..",
    )

    fun primary(button: AbstractWidget): Boolean =
        (button.message.contents as? TranslatableContents)?.key == PRIMARY_KEY

    fun draw(graphics: GuiGraphicsExtractor, buttons: List<AbstractWidget>, primary: (AbstractWidget) -> Boolean, now: Long) {
        val gifts = buttons.filter { it.width >= GIFT_MIN_WIDTH }
        gifts.forEach { wrap(graphics, it, primary(it)) }
        buttons.forEach { cap(graphics, it) }
        gifts.filter(primary).forEach { bow(graphics, it, now) }
    }

    private fun wrap(graphics: GuiGraphicsExtractor, button: AbstractWidget, primary: Boolean) {
        val paper = if (primary) GiftPalette.RED else GiftPalette.GREEN
        val hot = button.active && button.isHoveredOrFocused
        val left = button.x
        val top = button.y
        val right = left + button.width
        val bottom = top + button.height

        graphics.fill(left, top, right, bottom, if (hot) GiftPalette.GOLD_LIGHT else paper.outline)
        graphics.fill(left + 1, top + 1, right - 1, bottom - 1, if (hot) paper.light else paper.base)
        if (!hot) flecks(graphics, left, top, right, bottom, paper)
        graphics.fill(left + 1, top + 1, right - 1, top + 3, if (hot) paper.corner else paper.light)
        graphics.fill(left + 1, top + 3, left + 2, bottom - 1, if (hot) paper.corner else paper.light)
        graphics.fill(right - 2, top + 3, right - 1, bottom - 1, paper.dark)
        graphics.fill(left + 1, bottom - 3, right - 1, bottom - 1, paper.dark)
        graphics.fill(left + 1, bottom - 3, left + 3, bottom - 2, paper.light)
        graphics.fill(right - 3, bottom - 2, right - 1, bottom - 1, paper.outline)

        if (primary) ribbon(graphics, left + RIBBON_INSET, top + 1, bottom - 1)

        val textLeft = if (primary) left + RIBBON_INSET + RIBBON_WIDTH else left
        val colour = when {
            !button.active -> GiftPalette.DISABLED
            hot -> GiftPalette.GOLD_SHINE
            else -> GiftPalette.TEXT
        }
        graphics.centeredText(Minecraft.getInstance().font, button.message, (textLeft + right) / 2, top + (button.height - 8) / 2 + 1, colour)
    }

    private fun cap(graphics: GuiGraphicsExtractor, button: AbstractWidget) {
        val left = button.x - 1
        val right = button.x + button.width + 1
        val top = button.y
        for (x in left until right) {
            val fromEdge = minOf(x - left, right - 1 - x)
            val rise = minOf(swell(x - left, HEAP_WIDTH, HEAP_RISE, top), fromEdge)
            val drop = SNOW_DEPTH + minOf(swell(x - left, HANG_WIDTH, HANG_DROP, top + 1), fromEdge)
            val crest = top - 1 - rise
            val hem = top + drop
            graphics.fill(x, crest, x + 1, crest + 1, GiftPalette.SNOW_TOP)
            graphics.fill(x, crest + 1, x + 1, hem - 1, GiftPalette.SNOW_BASE)
            graphics.fill(x, hem - 1, x + 1, hem, GiftPalette.SNOW_SHADE)
            graphics.fill(x, hem, x + 1, hem + 1, GiftPalette.SNOW_EDGE)
            val patch = hash((x - left) / 4, top + 5)
            if (patch % 3 == 0) graphics.fill(x, hem - 2, x + 1, hem - 1, GiftPalette.SNOW_FLECK)
        }
        if (button.height >= ICICLE_MIN_HEIGHT) icicles(graphics, left, right, top)
    }

    private fun bow(graphics: GuiGraphicsExtractor, button: AbstractWidget, now: Long) {
        val hop = if (button.isHoveredOrFocused) (BOW_HOP * abs(sin(now / BOW_HOP_MILLIS))).toInt() else 0
        val left = button.x + RIBBON_INSET + RIBBON_WIDTH / 2 - BOW.first().length / 2
        val top = button.y - BOW_RISE - hop
        BOW.forEachIndexed { row, pixels ->
            pixels.forEachIndexed { column, pixel ->
                val colour = when (pixel) {
                    'o' -> GiftPalette.GOLD_OUTLINE
                    'd' -> GiftPalette.GOLD_DARK
                    'm' -> GiftPalette.GOLD_BASE
                    'l' -> GiftPalette.GOLD_LIGHT
                    'h' -> GiftPalette.GOLD_SHINE
                    else -> return@forEachIndexed
                }
                graphics.fill(left + column, top + row, left + column + 1, top + row + 1, colour)
            }
        }
    }

    private fun ribbon(graphics: GuiGraphicsExtractor, x: Int, top: Int, bottom: Int) {
        graphics.fill(x, top, x + RIBBON_WIDTH, bottom, GiftPalette.GOLD_BASE)
        graphics.fill(x, top, x + 1, bottom, GiftPalette.GOLD_OUTLINE)
        graphics.fill(x + 1, top, x + 2, bottom, GiftPalette.GOLD_LIGHT)
        graphics.fill(x + RIBBON_WIDTH - 1, top, x + RIBBON_WIDTH, bottom, GiftPalette.GOLD_OUTLINE)
        graphics.fill(x + 1, bottom - 2, x + RIBBON_WIDTH - 1, bottom, GiftPalette.GOLD_DARK)
    }

    private fun flecks(graphics: GuiGraphicsExtractor, left: Int, top: Int, right: Int, bottom: Int, paper: GiftPalette.Paper) {
        val room = (bottom - top - 12).coerceAtLeast(1)
        for ((index, x) in (left + 6 until right - 8 step FLECK_SPACING).withIndex()) {
            val seed = hash(index, top + left)
            if (seed % FLECK_SKIP == 0) continue
            val fleckX = (x + seed / 7 % 10).coerceAtMost(right - FLECK_EDGE)
            val fleckY = top + 7 + seed / 13 % room
            graphics.fill(fleckX, fleckY, fleckX + 4, fleckY + 1, paper.fleck)
            graphics.fill(fleckX + 1, fleckY + 1, fleckX + 6, fleckY + 2, paper.fleck)
        }
    }

    private fun swell(offset: Int, width: Int, height: Int, salt: Int): Int {
        val peak = hash(offset / width, salt) % (height + 1)
        val within = offset % width
        return minOf(peak, within, width - 1 - within)
    }

    private fun icicles(graphics: GuiGraphicsExtractor, left: Int, right: Int, top: Int) {
        val heaps = (right - left) / HANG_WIDTH
        for (heap in 1 until heaps - 1) {
            if (hash(heap, top + 9) % ICICLE_EVERY != 0) continue
            val offset = heap * HANG_WIDTH + HANG_WIDTH / 2
            val hem = top + SNOW_DEPTH + swell(offset, HANG_WIDTH, HANG_DROP, top + 1) + 1
            val length = 2 + hash(heap, top + 3) % 2
            graphics.fill(left + offset, hem, left + offset + 1, hem + length, GiftPalette.ICE)
            graphics.fill(left + offset + 1, hem, left + offset + 2, hem + 1, GiftPalette.SNOW_EDGE)
        }
    }
}
