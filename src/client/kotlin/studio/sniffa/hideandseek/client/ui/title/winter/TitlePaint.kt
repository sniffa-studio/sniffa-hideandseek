package studio.sniffa.hideandseek.client.ui.title.winter

import kotlin.math.floor

object TitlePaint {

    val BULBS = intArrayOf(0xC8102E, 0xE8B33A, 0x2FA85A, 0x3D9CFF)

    fun blend(a: Int, b: Int, t: Double): Int {
        fun ch(shift: Int) = ((a shr shift and 0xFF) * (1 - t) + (b shr shift and 0xFF) * t).toInt() and 0xFF
        return (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    fun argb(alpha: Int, rgb: Int): Int = (alpha.coerceIn(0, 255) shl 24) or (rgb and 0xFFFFFF)

    fun floorMod(value: Double, mod: Double): Double = value - floor(value / mod) * mod

    fun hash(a: Int, b: Int): Int {
        var h = a * 374761393 + b * 668265263
        h = (h xor (h ushr 13)) * 1274126177
        return (h xor (h ushr 16)) and 0x7FFFFFFF
    }
}
