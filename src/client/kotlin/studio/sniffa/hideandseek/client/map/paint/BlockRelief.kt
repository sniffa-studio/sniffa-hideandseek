package studio.sniffa.hideandseek.client.map.paint

import studio.sniffa.hideandseek.client.map.MapGround
import java.util.stream.IntStream
import kotlin.math.max
import kotlin.math.min

class BlockRelief(private val ground: MapGround, private val paint: MapPaint) {

    private val size = ground.size
    private val tops = paint.paint()
    private val sun = sunLine()
    private val around = paint.blurred(FloatArray(size * size) { ground.rises[it].toFloat() }, 3)

    fun build(): IntArray {
        val wide = size * SCALE
        val image = IntArray(wide * wide)
        IntStream.range(0, wide).parallel().forEach { line ->
            for (x in 0 until size) {
                val cell = line * size + x
                if (ground.blockAt(cell) == MapGround.NOTHING) continue
                for (half in 0..1) image[line * wide + x * SCALE + half] = seen(cell, x, line, half)
            }
        }
        return image
    }

    private fun seen(cell: Int, x: Int, line: Int, half: Int): Int {
        val rise = ground.riseAt(cell)
        val row = ground.rowAt(cell)
        val at = row * size + x
        val block = ground.blockAt(cell)
        val shade = shade(at, x, row, rise)

        if (!ground.frontAt(cell)) {
            val open = ground.rises[at] == rise
            if (open && paint.flat(at) && rise <= WATER_LEVEL) return sunk(tops[at], shade)
            val lower = line + rise - row * 2
            val grain = paint.grain(block, lower * 2 + half)
            val colour = if (open && !paint.flat(at)) tops[at] else paint.top(block)
            val rim = if (lower == 0 && dropsBehind(cell, rise)) RIM else 1f
            return lit(colour, (1f - nook(at, rise) * NOOK) * grain * rim, shade)
        }

        val foot = if (row + 1 < size) rise - ground.rises[at + size] else FOOT
        val contact = 1f - CONTACT * (1f - min(1f, max(0, foot) / FOOT.toFloat()))
        return lit(paint.front(block, half), FRONT_LIGHT * contact, shade)
    }

    private fun shade(at: Int, x: Int, row: Int, rise: Int): Float {
        val here = sun[at]
        val beside = if (x > 0) sun[at - 1] else here
        val below = if (row + 1 < size) sun[at + size] else here
        fun covered(line: Float) = ((line - rise) / SOFTNESS).coerceIn(0f, 1f)
        return covered(here) * 0.5f + covered(beside) * 0.25f + covered(below) * 0.25f
    }

    private fun nook(at: Int, rise: Int): Float = ((around[at] - rise) / NOOK_DEPTH).coerceIn(0f, 1f)

    private fun dropsBehind(cell: Int, rise: Int): Boolean =
        cell >= size && rise - ground.riseAt(cell - size) >= RIM_DROP

    private fun sunLine(): FloatArray {
        val line = FloatArray(size * size) { DARKLESS }
        for (z in size - 2 downTo 0) for (x in 1 until size) {
            val from = (z + 1) * size + x - 1
            line[z * size + x] = max(line[from], ground.rises[from].toFloat()) - SUN_DROP
        }
        return line
    }

    private fun sunk(argb: Int, shade: Float): Int {
        val alpha = argb ushr 24
        return min(255, alpha + (shade * WATER_SHADE).toInt()) shl 24 or (argb and 0xFFFFFF)
    }

    private fun lit(argb: Int, light: Float, shade: Float): Int {
        fun part(shift: Int, dark: Float): Int {
            val by = light * (1f - shade * (1f - dark))
            return ((argb shr shift and 0xFF) * by).toInt().coerceIn(0, 255) shl shift
        }
        return OPAQUE or part(16, 0.70f) or part(8, 0.77f) or part(0, 0.90f)
    }

    companion object {
        const val SCALE = 2
        const val LIFT = 1.0 / SCALE

        private const val OPAQUE = 0xFF shl 24
        private const val WATER_LEVEL = 1
        private const val WATER_SHADE = 60f
        private const val DARKLESS = -1000f
        private const val SUN_DROP = 2.2f
        private const val SOFTNESS = 2.5f
        private const val NOOK = 0.28f
        private const val NOOK_DEPTH = 9f
        private const val RIM = 1.1f
        private const val RIM_DROP = 3
        private const val FRONT_LIGHT = 0.84f
        private const val FOOT = 4
        private const val CONTACT = 0.22f
    }
}
