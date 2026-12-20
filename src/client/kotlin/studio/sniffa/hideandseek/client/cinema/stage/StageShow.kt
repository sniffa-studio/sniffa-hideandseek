package studio.sniffa.hideandseek.client.cinema.stage

import net.minecraft.world.item.component.FireworkExplosion
import net.minecraft.world.phys.Vec3
import org.joml.Vector3f

class FireworkBurst(val at: Long, val x: Double, val y: Double, val z: Double, val explosion: FireworkExplosion) {
    var fired = false
}

class StageShow(
    val startedAt: Long,
    val length: Long,
    val spots: List<Vec3>,
    val reveals: LongArray,
    val centre: Vec3,
    val facing: Vec3,
    val side: Vec3,
    val tint: Vector3f?,
    val brightness: Float,
    val sweep: Boolean,
    val confetti: Boolean,
) {
    var drumAt = 0L
    val burst = BooleanArray(spots.size)
    val fireworks = ArrayList<FireworkBurst>()

    companion object {
        const val DRUM_MILLIS = 1800L
    }
}
