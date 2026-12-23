package studio.sniffa.hideandseek.client.ui.queue

import net.minecraft.client.gui.GuiGraphicsExtractor
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.argb
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.blend
import studio.sniffa.hideandseek.client.ui.title.winter.TitlePaint.hash

object SnowNumber {

    private const val CELL = 5
    private const val ROWS = 7
    private const val COLUMNS = 5
    private const val GAP = 4
    private const val EDGE = 2
    private const val DEPTH = 4

    const val HEIGHT = ROWS * CELL + DEPTH

    private const val OUTLINE = 0xFF1A0B22.toInt()
    private const val SIDE = 0xFF9A5414.toInt()
    private const val SIDE_DARK = 0xFF6E3710.toInt()
    private const val TOP = 0xFFE48A
    private const val BOTTOM = 0xF0A02C
    private const val SHINE = 0xFFFFF3C4.toInt()
    private const val SNOW = 0xFFF7FBFF.toInt()
    private const val SNOW_SHADE = 0xFFB9D3F5.toInt()

    private val DIGITS = listOf(
        listOf(".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."),
        listOf("..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."),
        listOf(".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"),
        listOf(".###.", "#...#", "....#", "..##.", "....#", "#...#", ".###."),
        listOf("...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."),
        listOf("#####", "#....", "####.", "....#", "....#", "#...#", ".###."),
        listOf(".###.", "#....", "#....", "####.", "#...#", "#...#", ".###."),
        listOf("#####", "....#", "...#.", "...#.", "..#..", "..#..", "..#.."),
        listOf(".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."),
        listOf(".###.", "#...#", "#...#", ".####", "....#", "....#", ".###."),
    )

    fun draw(graphics: GuiGraphicsExtractor, number: Int) {
        val digits = number.toString().map { it - '0' }
        val width = digits.size * (COLUMNS * CELL + GAP) - GAP
        val cells = digits.flatMapIndexed { place, digit ->
            val left = place * (COLUMNS * CELL + GAP) - width / 2
            DIGITS[digit].flatMapIndexed { row, pixels ->
                pixels.indices.filter { pixels[it] == '#' }.map { column -> Cell(left + column * CELL, row, column, DIGITS[digit]) }
            }
        }
        for (cell in cells) {
            graphics.fill(cell.x - EDGE, cell.y - EDGE, cell.x + CELL + EDGE, cell.y + CELL + DEPTH + EDGE, OUTLINE)
        }
        for (cell in cells) {
            graphics.fill(cell.x, cell.y + CELL, cell.x + CELL, cell.y + CELL + DEPTH, SIDE)
            graphics.fill(cell.x, cell.y + CELL + DEPTH - 1, cell.x + CELL, cell.y + CELL + DEPTH, SIDE_DARK)
        }
        cells.forEach { face(graphics, it) }
        cells.filter { !it.has(-1, 0) }.forEach { snow(graphics, it) }
    }

    private class Cell(val x: Int, val row: Int, val column: Int, private val digit: List<String>) {
        val y = row * CELL

        fun has(down: Int, right: Int): Boolean = digit.getOrNull(row + down)?.getOrNull(column + right) == '#'
    }

    private fun face(graphics: GuiGraphicsExtractor, cell: Cell) {
        val upper = argb(0xFF, blend(TOP, BOTTOM, cell.row / ROWS.toDouble()))
        val lower = argb(0xFF, blend(TOP, BOTTOM, (cell.row + 1) / ROWS.toDouble()))
        graphics.fillGradient(cell.x, cell.y, cell.x + CELL, cell.y + CELL, upper, lower)
        if (!cell.has(0, -1)) graphics.fill(cell.x, cell.y, cell.x + 1, cell.y + CELL, SHINE)
    }

    private fun snow(graphics: GuiGraphicsExtractor, cell: Cell) {
        val rise = if (cell.row == 0) 1 else 0
        val from = if (cell.has(0, -1)) cell.x else cell.x - 1
        val to = if (cell.has(0, 1)) cell.x + CELL else cell.x + CELL + 1
        for (x in from until to) {
            val drop = 1 + hash((x + 400) / 2, cell.row) % if (cell.row == 0) 3 else 2
            graphics.fill(x, cell.y - rise, x + 1, cell.y + drop, SNOW)
            graphics.fill(x, cell.y + drop, x + 1, cell.y + drop + 1, SNOW_SHADE)
        }
    }
}
