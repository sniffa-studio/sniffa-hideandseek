package studio.sniffa.hideandseek.client.ui.title.winter

object GiftPalette {

    class Paper(val outline: Int, val dark: Int, val base: Int, val fleck: Int, val light: Int, val corner: Int)

    val RED = Paper(
        0xFF4A0A1C.toInt(), 0xFF8A0E27.toInt(), 0xFFB3122F.toInt(),
        0xFFA9102C.toInt(), 0xFFD02B46.toInt(), 0xFFE95268.toInt(),
    )
    val GREEN = Paper(
        0xFF0B3522.toInt(), 0xFF145A30.toInt(), 0xFF1E7A3F.toInt(),
        0xFF1B7039.toInt(), 0xFF319A56.toInt(), 0xFF55BC78.toInt(),
    )

    const val GOLD_OUTLINE = 0xFF58311D.toInt()
    const val GOLD_DARK = 0xFFA5662A.toInt()
    const val GOLD_BASE = 0xFFD79A3C.toInt()
    const val GOLD_LIGHT = 0xFFF6D36F.toInt()
    const val GOLD_SHINE = 0xFFFFF0B8.toInt()

    const val SNOW_TOP = 0xFFFFFFFF.toInt()
    const val SNOW_BASE = 0xFFF0F7FF.toInt()
    const val SNOW_FLECK = 0xFFDCECFC.toInt()
    const val SNOW_SHADE = 0xFFC3DEF6.toInt()
    const val SNOW_EDGE = 0xFF9CC6EA.toInt()
    const val ICE = 0xFFB4E2FF.toInt()

    const val TEXT = 0xFFFFFFFF.toInt()
    const val DISABLED = 0xFFA0A0A0.toInt()
}
