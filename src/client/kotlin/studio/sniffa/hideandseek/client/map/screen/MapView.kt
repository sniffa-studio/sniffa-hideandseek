package studio.sniffa.hideandseek.client.map.screen

import net.minecraft.client.gui.navigation.ScreenRectangle
import studio.sniffa.hideandseek.client.map.MapState
import kotlin.math.abs
import kotlin.math.exp

class MapView(
    private val map: MapState.ReadyMap,
    private val window: () -> ScreenRectangle,
) {

    private var lookX = map.meta.originX + map.meta.size / 2.0
    private var lookZ = map.meta.originZ + map.meta.size / 2.0

    private var zoom = 1.0
    private var wantedZoom = 1.0
    private var anchorX = 0.0
    private var anchorY = 0.0
    private var movedAt = 0L

    private val middleX: Double get() = window().left() + window().width() / 2.0
    private val middleY: Double get() = window().top() + window().height() / 2.0

    private val fitScale: Double
        get() = minOf(window().width(), window().height() - 2 * MARGIN).toDouble() / map.meta.size

    val scale: Double get() = fitScale * zoom

    fun pan(dragX: Double, dragY: Double) {
        lookX -= dragX / scale
        lookZ -= dragY / scale
        clamp()
    }

    fun zoomAt(mouseX: Double, mouseY: Double, scrollY: Double) {
        wantedZoom = (wantedZoom * if (scrollY > 0) ZOOM_STEP else 1 / ZOOM_STEP).coerceIn(1.0, MOST_ZOOM)
        anchorX = mouseX
        anchorY = mouseY
    }

    fun glide(now: Long) {
        val elapsed = (now - movedAt).coerceIn(0L, 100L)
        movedAt = now
        if (zoom == wantedZoom) return

        val underX = toWorldX(anchorX)
        val underZ = toWorldZ(anchorY)
        zoom += (wantedZoom - zoom) * (1.0 - exp(-elapsed / GLIDE_MILLIS))
        if (abs(zoom - wantedZoom) < 0.002) zoom = wantedZoom

        lookX = underX - (anchorX - middleX) / scale
        lookZ = underZ - (anchorY - middleY) / scale
        clamp()
    }

    private fun clamp() {
        lookX = held(lookX, map.meta.originX.toDouble(), window().width() / 2.0 / scale)
        lookZ = held(lookZ, map.meta.originZ.toDouble(), (window().height() / 2.0 - MARGIN) / scale)
    }

    private fun held(look: Double, origin: Double, halfVisible: Double): Double {
        val span = map.meta.size.toDouble()
        if (halfVisible * 2 >= span) {
            return origin + span / 2.0
        }
        return look.coerceIn(origin + halfVisible, origin + span - halfVisible)
    }

    fun toScreenX(worldX: Double) = middleX + (worldX - lookX) * scale
    fun toScreenZ(worldZ: Double) = middleY + (worldZ - lookZ) * scale
    fun toWorldX(atX: Double) = lookX + (atX - middleX) / scale
    fun toWorldZ(atZ: Double) = lookZ + (atZ - middleY) / scale

    companion object {
        private const val MARGIN = 24
        private const val GLIDE_MILLIS = 60.0
        private const val ZOOM_STEP = 1.3
        private const val MOST_ZOOM = 8.0
    }
}
