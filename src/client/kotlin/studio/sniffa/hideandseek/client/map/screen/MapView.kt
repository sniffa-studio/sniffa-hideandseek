package studio.sniffa.hideandseek.client.map.screen

import studio.sniffa.hideandseek.client.map.MapState

class MapView(
    private val map: MapState.ReadyMap,
    private val width: () -> Int,
    private val height: () -> Int,
) {

    private var lookX = map.meta.originX + map.meta.size / 2.0
    private var lookZ = map.meta.originZ + map.meta.size / 2.0

    private var zoom = 1.0

    private val fitScale: Double
        get() = minOf(width() - 2 * INSET, height() - 2 * INSET).toDouble() / map.meta.size

    val scale: Double get() = fitScale * zoom

    fun pan(dragX: Double, dragY: Double) {
        lookX -= dragX / scale
        lookZ -= dragY / scale
        clamp()
    }

    fun zoomAt(mouseX: Double, mouseY: Double, scrollY: Double) {
        val underX = toWorldX(mouseX)
        val underZ = toWorldZ(mouseY)

        zoom = (zoom * if (scrollY > 0) ZOOM_STEP else 1 / ZOOM_STEP).coerceIn(1.0, MOST_ZOOM)

        lookX = underX - (mouseX - width() / 2.0) / scale
        lookZ = underZ - (mouseY - height() / 2.0) / scale
        clamp()
    }

    private fun clamp() {
        lookX = held(lookX, map.meta.originX.toDouble(), (width() - 2 * INSET) / 2.0 / scale)
        lookZ = held(lookZ, map.meta.originZ.toDouble(), (height() - 2 * INSET) / 2.0 / scale)
    }

    private fun held(look: Double, origin: Double, halfVisible: Double): Double {
        val span = map.meta.size.toDouble()
        if (halfVisible * 2 >= span) {
            return origin + span / 2.0
        }
        return look.coerceIn(origin + halfVisible, origin + span - halfVisible)
    }

    fun toScreenX(worldX: Double) = width() / 2.0 + (worldX - lookX) * scale
    fun toScreenZ(worldZ: Double) = height() / 2.0 + (worldZ - lookZ) * scale
    fun toWorldX(atX: Double) = lookX + (atX - width() / 2.0) / scale
    fun toWorldZ(atZ: Double) = lookZ + (atZ - height() / 2.0) / scale

    companion object {
        const val INSET = 19
        private const val ZOOM_STEP = 1.3
        private const val MOST_ZOOM = 8.0
    }
}
