package studio.sniffa.hideandseek.client.cinema.film

import net.minecraft.world.phys.Vec3
import kotlin.math.atan2
import kotlin.math.sqrt

object FilmCamera {

    fun frame(playing: Film, homeX: Double, homeY: Double, homeZ: Double, homeYaw: Float, homePitch: Float): DoubleArray {
        val now = System.currentTimeMillis() - playing.startedAt

        val home = Vec3(homeX, homeY, homeZ)
        val homeShot = Shot(home, home.add(Vec3.directionFromRotation(homePitch, homeYaw)))

        val keys = playing.keys
        var index = 0
        while (index < keys.size - 2 && keys[index + 1].at <= now) {
            index++
        }
        val from = keys[index]
        val to = keys[index + 1]
        val span = (to.at - from.at).coerceAtLeast(1L).toDouble()
        val raw = ((now - from.at) / span).coerceIn(0.0, 1.0)
        val progress = smooth(raw)

        val a = from.shot ?: homeShot
        val b = to.shot ?: homeShot
        val eye = a.eye.lerp(b.eye, progress)
        val look = a.look.lerp(b.look, progress).subtract(eye)

        val flat = sqrt(look.x * look.x + look.z * look.z)
        val yaw = Math.toDegrees(atan2(-look.x, look.z))
        val pitch = -Math.toDegrees(atan2(look.y, flat))
        return doubleArrayOf(eye.x, eye.y, eye.z, yaw, pitch)
    }

    private fun smooth(value: Double): Double = value * value * (3.0 - 2.0 * value)
}
