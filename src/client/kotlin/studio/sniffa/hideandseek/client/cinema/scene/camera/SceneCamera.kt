package studio.sniffa.hideandseek.client.cinema.scene.camera

import net.minecraft.client.Minecraft
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.phys.Vec3
import studio.sniffa.hideandseek.client.cinema.scene.PlayingScene
import studio.sniffa.hideandseek.client.cinema.scene.SceneDirector
import studio.sniffa.hideandseek.client.math.Easing.ease
import studio.sniffa.hideandseek.client.math.Easing.smooth
import studio.sniffa.hideandseek.client.math.Easing.wrap

object SceneCamera {

    private const val OPEN_DISTANCE = 9.0
    private const val CLOSE_DISTANCE = 2.6
    private const val OPEN_HEIGHT = 2.8
    private const val CLOSE_HEIGHT = 1.4
    private const val OPEN_SIDE = 38.0
    private const val CLOSE_SIDE = 18.0
    private const val SEATED_LOOK = 1.15
    private const val STANDING_LOOK = 1.55
    private const val FOLLOW_DISTANCE = 3.4
    private const val FOLLOW_HEIGHT = 1.85
    private const val FOLLOW_SHOULDER = 14.0
    private const val ANGLE_RATE = 1.4
    private const val DISTANCE_RATE = 1.1
    private const val HEIGHT_RATE = 1.3
    private const val ANCHOR_RATE = 7.0
    private const val LOOK_RATE = 4.0
    private const val STAND_AFTER_PHONE = 0.2

    fun frame(): DoubleArray? {
        val client = Minecraft.getInstance()
        val level = client.level ?: return null
        val partial = client.deltaTracker.getGameTimeDeltaPartialTick(false)
        val entry = SceneDirector.playing.entries.firstOrNull { level.getEntity(it.key) != null && !SceneDirector.revealDone(it.value) } ?: return null
        val scene = entry.value
        val figure = level.getEntity(entry.key) as? LivingEntity ?: return null
        val at = figure.getPosition(partial)
        val revealFrom = scene.revealFrom
        if (scene.revealAt != 0L && revealFrom != null) {
            return RevealShot.frame(scene, figure, at, revealFrom, partial)
        }
        RevealShot.resetFov()
        return orbitFrame(scene, figure, at, partial)
    }

    private fun orbitFrame(scene: PlayingScene, figure: LivingEntity, at: Vec3, partial: Float): DoubleArray {
        val chair = scene.chair ?: at.also {
            scene.chair = it
            scene.facing = figure.getPreciseBodyRotation(partial)
        }
        val now = System.nanoTime()
        val dt = if (scene.lastNanos == 0L) 0.0 else ((now - scene.lastNanos) / 1.0e9).coerceIn(0.0, 0.1)
        scene.lastNanos = now
        val time = (now - scene.startedAt) / 1.0e9
        val length = scene.clip.length.toDouble()
        val seated = time <= length
        val want = wanted(scene, figure, partial, time, length, seated)
        val wantAnchor = if (seated) chair else at
        approach(scene, want, wantAnchor, seated, dt)
        val anchor = scene.anchor!!
        val radians = Math.toRadians(scene.angle)
        val orbit = anchor.add(-Math.sin(radians) * scene.distance, scene.height, Math.cos(radians) * scene.distance)
        val start = scene.cameraStart
        val eye = if (seated && start != null) {
            start.lerp(orbit, smooth(smooth((time / length).coerceIn(0.0, 1.0))))
        } else {
            orbit
        }
        val target = (if (seated) at else anchor).add(0.0, scene.look, 0.0)
        val safe = CameraCollision.steady(scene, figure, target, eye, dt)
        val towards = target.subtract(safe)
        val flat = Math.sqrt(towards.x * towards.x + towards.z * towards.z)
        val yaw = Math.toDegrees(Math.atan2(-towards.x, towards.z))
        val pitch = -Math.toDegrees(Math.atan2(towards.y, flat))
        return doubleArrayOf(safe.x, safe.y, safe.z, yaw, pitch)
    }

    private class Framing(val angle: Double, val distance: Double, val height: Double, val look: Double)

    private fun wanted(scene: PlayingScene, figure: LivingEntity, partial: Float, time: Double, length: Double, seated: Boolean): Framing {
        if (seated) {
            val progress = smooth((time / length).coerceIn(0.0, 1.0))
            val rise = smooth(((time - scene.clip.phoneGone - STAND_AFTER_PHONE) / 1.4).coerceIn(0.0, 1.0))
            return Framing(
                scene.facing + OPEN_SIDE + (CLOSE_SIDE - OPEN_SIDE) * progress,
                OPEN_DISTANCE + (CLOSE_DISTANCE - OPEN_DISTANCE) * progress,
                OPEN_HEIGHT + (CLOSE_HEIGHT - OPEN_HEIGHT) * progress,
                SEATED_LOOK + (STANDING_LOOK - SEATED_LOOK) * rise,
            )
        }
        return Framing(
            figure.getPreciseBodyRotation(partial) + 180.0 + FOLLOW_SHOULDER,
            FOLLOW_DISTANCE,
            FOLLOW_HEIGHT,
            STANDING_LOOK,
        )
    }

    private fun approach(scene: PlayingScene, want: Framing, wantAnchor: Vec3, seated: Boolean, dt: Double) {
        if (scene.angle.isNaN() || seated) {
            scene.angle = want.angle
            scene.distance = want.distance
            scene.height = want.height
            scene.look = want.look
            scene.anchor = wantAnchor
            return
        }
        scene.angle += wrap(want.angle - scene.angle) * ease(dt, ANGLE_RATE)
        scene.distance += (want.distance - scene.distance) * ease(dt, DISTANCE_RATE)
        scene.height += (want.height - scene.height) * ease(dt, HEIGHT_RATE)
        scene.look += (want.look - scene.look) * ease(dt, LOOK_RATE)
        scene.anchor = scene.anchor!!.lerp(wantAnchor, ease(dt, ANCHOR_RATE))
    }
}
