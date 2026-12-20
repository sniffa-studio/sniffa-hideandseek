package studio.sniffa.hideandseek.client.cinema.scene.camera

import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.level.ClipContext
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3
import studio.sniffa.hideandseek.client.cinema.scene.PlayingScene
import studio.sniffa.hideandseek.client.cinema.scene.SceneEasing.ease

object CameraCollision {

    private const val WALL_MARGIN = 0.3
    private const val CAMERA_RADIUS = 0.22
    private const val REACH_BACK_RATE = 1.2

    fun steady(scene: PlayingScene, figure: LivingEntity, target: Vec3, eye: Vec3, dt: Double): Vec3 {
        val offset = eye.subtract(target)
        val wanted = offset.length()
        if (wanted < 1.0e-3) {
            return eye
        }
        val direction = offset.scale(1.0 / wanted)
        val side = direction.cross(Vec3(0.0, 1.0, 0.0)).let { if (it.lengthSqr() < 1.0e-6) Vec3(1.0, 0.0, 0.0) else it.normalize() }
        val up = side.cross(direction).normalize()
        var free = wanted
        for (shift in listOf(Vec3.ZERO, side.scale(CAMERA_RADIUS), side.scale(-CAMERA_RADIUS), up.scale(CAMERA_RADIUS), up.scale(-CAMERA_RADIUS))) {
            val from = target.add(shift)
            val reached = clear(figure, from, from.add(offset)).subtract(from).length()
            if (shift != Vec3.ZERO && reached < 0.05) {
                continue
            }
            free = Math.min(free, reached)
        }
        val reach = scene.reach
        scene.reach = when {
            reach.isNaN() || free < reach -> free
            else -> reach + (free - reach) * ease(dt, REACH_BACK_RATE)
        }
        return target.add(direction.scale(Math.min(wanted, scene.reach)))
    }

    private fun clear(figure: LivingEntity, from: Vec3, to: Vec3): Vec3 {
        val hit = figure.level().clip(ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, figure))
        if (hit.type == HitResult.Type.MISS) {
            return to
        }
        val back = from.subtract(hit.location)
        val length = back.length()
        if (length < 1.0e-3) {
            return from
        }
        return hit.location.add(back.scale(Math.min(WALL_MARGIN, length) / length))
    }
}
