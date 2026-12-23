package studio.sniffa.hideandseek.client.cinema.film.script

import net.minecraft.world.phys.Vec3
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object Facing {

    fun of(yawDegrees: Float): Vec3 {
        val yaw = Math.toRadians(yawDegrees.toDouble())
        return Vec3(-sin(yaw), 0.0, cos(yaw))
    }

    fun mean(yaws: List<Float>): Vec3 {
        var x = 0.0
        var z = 0.0
        for (yaw in yaws) {
            val direction = of(yaw)
            x += direction.x
            z += direction.z
        }
        val length = sqrt(x * x + z * z)
        return if (length < 1.0e-6) of(yaws.first()) else Vec3(x / length, 0.0, z / length)
    }
}
