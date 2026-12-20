package studio.sniffa.hideandseek.client.ui.hud.role

object RoleHudStyle {
    const val ICON = 9
    const val ICON_GAP = 3
    const val MARGIN = 6
    const val LETTER_GAP = 1
    const val POP_MILLIS = 450f
    const val POP_SCALE = 0.45f
    const val TITLE = 0xFFEAF4FF.toInt()
    const val GOLD = 0xFFF2C65A.toInt()

    fun ease(value: Float): Float {
        val t = 1f - value.coerceIn(0f, 1f)
        return 1f - t * t * t
    }

    fun blend(from: Int, to: Int, amount: Float): Int {
        val t = amount.coerceIn(0f, 1f)
        var result = 0
        for (shift in intArrayOf(24, 16, 8, 0)) {
            val a = (from shr shift) and 0xFF
            val b = (to shr shift) and 0xFF
            result = result or (((a + (b - a) * t).toInt().coerceIn(0, 255)) shl shift)
        }
        return result
    }
}
