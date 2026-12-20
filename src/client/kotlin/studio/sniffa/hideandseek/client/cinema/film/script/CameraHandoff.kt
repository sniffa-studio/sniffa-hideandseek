package studio.sniffa.hideandseek.client.cinema.film.script

import net.minecraft.world.phys.Vec3
import studio.sniffa.hideandseek.net.payload.cinema.film.CameraPayload

object CameraHandoff {

    private const val EYE_HEIGHT = 1.62
    private const val CAMERA_START_FRESH_MILLIS = 2000L

    private class CameraStart(val eye: Vec3, val at: Long)

    private var cameraStart: CameraStart? = null

    fun offer(payload: CameraPayload) {
        cameraStart = CameraStart(Vec3(payload.x, payload.y + EYE_HEIGHT, payload.z), System.currentTimeMillis())
    }

    fun take(): Vec3? {
        val start = cameraStart ?: return null
        cameraStart = null
        return if (System.currentTimeMillis() - start.at <= CAMERA_START_FRESH_MILLIS) start.eye else null
    }
}
