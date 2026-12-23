package studio.sniffa.hideandseek.client.border.seam

import net.minecraft.world.phys.Vec3
import studio.sniffa.hideandseek.client.border.BorderZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.hypot

class SeamArc(val from: Double, val to: Double, val facing: Double) {

    companion object {
        fun visible(ring: BorderZone.Ring, camera: Vec3, reach: Double): SeamArc? {
            val radius = ring.radius
            if (radius <= 0.0) return null
            val dx = camera.x - ring.centerX
            val dz = camera.z - ring.centerZ
            val away = hypot(dx, dz)
            if (abs(radius - away) > reach) return null
            val facing = atan2(dz, dx)
            val spread = if (away < 1.0e-6) {
                Math.PI
            } else {
                val cosine = (radius * radius + away * away - reach * reach) / (2.0 * radius * away)
                if (cosine > 1.0) return null
                acos(cosine.coerceAtLeast(-1.0))
            }
            return SeamArc(facing - spread, facing + spread, facing)
        }
    }
}
