package studio.sniffa.hideandseek.client.cinema.scene

import net.minecraft.client.Minecraft
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.level.ClipContext
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3
import studio.sniffa.hideandseek.client.cinema.scene.SceneDirector.REVEAL_MILLIS
import studio.sniffa.hideandseek.client.cinema.scene.SceneEasing.cubic
import studio.sniffa.hideandseek.client.cinema.scene.SceneEasing.ease
import studio.sniffa.hideandseek.client.cinema.scene.SceneEasing.smooth
import studio.sniffa.hideandseek.client.cinema.scene.SceneEasing.wrap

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
    private const val OPEN_PUSH = 0.12
    private const val SWOOP_AT = 1.15
    private const val SWOOP_SECONDS = 0.95
    private const val HERO_TURN = 35.0
    private const val HERO_DISTANCE = 2.3
    private const val HERO_CLOSE = 1.8
    private const val HERO_HEIGHT = 0.55
    private const val HERO_RISE = 0.15
    private const val HERO_DRIFT = 8.0
    private const val HERO_LOOK = 1.65
    private const val FLASH_AT = 1.4
    private const val CLOSE_AT = 4.0
    private const val STAND_AFTER_PHONE = 0.2
    private const val CLOSE_FROM = 0.95
    private const val CLOSE_TO = 0.78
    private const val CLOSE_EYE = 1.62
    private const val WALL_MARGIN = 0.3
    private const val CAMERA_RADIUS = 0.22
    private const val REACH_BACK_RATE = 1.2

    @Volatile
    private var fovShift = 0f

    fun fovOffset(): Float = fovShift

    fun resetFov() {
        fovShift = 0f
    }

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
            return revealFrame(scene, figure, at, revealFrom, partial)
        }
        fovShift = 0f
        return orbitFrame(scene, figure, at, partial)
    }

    private fun revealFrame(scene: PlayingScene, figure: LivingEntity, at: Vec3, revealFrom: Vec3, partial: Float): DoubleArray {
        val now = System.nanoTime()
        val dt = if (scene.lastNanos == 0L) 0.0 else ((now - scene.lastNanos) / 1.0e9).coerceIn(0.0, 0.1)
        scene.lastNanos = now
        val shot = (now - scene.revealAt) / 1.0e9
        val head = at.add(0.0, HERO_LOOK, 0.0)
        val startOffset = revealFrom.subtract(at)
        val startAngle = Math.toDegrees(Math.atan2(-startOffset.x, startOffset.z))
        val pushed = revealFrom.lerp(head, OPEN_PUSH * smooth((shot / SWOOP_AT).coerceIn(0.0, 1.0)))
        cue(scene, shot)
        val eye = if (shot >= CLOSE_AT) {
            val facing = Math.toRadians(figure.getPreciseBodyRotation(partial).toDouble())
            val close = CLOSE_FROM + (CLOSE_TO - CLOSE_FROM) * smooth(((shot - CLOSE_AT) / (REVEAL_MILLIS / 1000.0 - CLOSE_AT)).coerceIn(0.0, 1.0))
            at.add(-Math.sin(facing) * close, CLOSE_EYE, Math.cos(facing) * close)
        } else if (shot < SWOOP_AT) {
            pushed
        } else {
            val from = revealFrom.lerp(head, OPEN_PUSH).subtract(at)
            val fromAngle = Math.toDegrees(Math.atan2(-from.x, from.z))
            val fromDistance = Math.sqrt(from.x * from.x + from.z * from.z)
            val heroAngle = startAngle + HERO_TURN
            val swoop = cubic(((shot - SWOOP_AT) / SWOOP_SECONDS).coerceIn(0.0, 1.0))
            val settle = smooth(((shot - SWOOP_AT - SWOOP_SECONDS) / (REVEAL_MILLIS / 1000.0 - SWOOP_AT - SWOOP_SECONDS)).coerceIn(0.0, 1.0))
            val angle = fromAngle + wrap(heroAngle - fromAngle) * swoop + HERO_DRIFT * settle
            val distance = fromDistance + (HERO_DISTANCE - fromDistance) * swoop + (HERO_CLOSE - HERO_DISTANCE) * settle
            val height = from.y + (HERO_HEIGHT - from.y) * swoop + HERO_RISE * settle
            val radians = Math.toRadians(angle)
            at.add(-Math.sin(radians) * distance, height, Math.cos(radians) * distance)
        }
        fovShift = heroFov(shot).toFloat()
        if (shot >= CLOSE_AT && scene.cues and 16 == 0) {
            scene.cues = scene.cues or 16
            scene.reach = Double.NaN
        }
        val safe = steady(scene, figure, head, eye, dt)
        val towards = head.subtract(safe)
        val flat = Math.sqrt(towards.x * towards.x + towards.z * towards.z)
        return doubleArrayOf(safe.x, safe.y, safe.z, Math.toDegrees(Math.atan2(-towards.x, towards.z)), -Math.toDegrees(Math.atan2(towards.y, flat)))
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
        val wantAngle: Double
        val wantDistance: Double
        val wantHeight: Double
        val wantLook: Double
        if (seated) {
            val progress = smooth((time / length).coerceIn(0.0, 1.0))
            wantAngle = scene.facing + OPEN_SIDE + (CLOSE_SIDE - OPEN_SIDE) * progress
            wantDistance = OPEN_DISTANCE + (CLOSE_DISTANCE - OPEN_DISTANCE) * progress
            wantHeight = OPEN_HEIGHT + (CLOSE_HEIGHT - OPEN_HEIGHT) * progress
            val rise = smooth(((time - scene.clip.phoneGone - STAND_AFTER_PHONE) / 1.4).coerceIn(0.0, 1.0))
            wantLook = SEATED_LOOK + (STANDING_LOOK - SEATED_LOOK) * rise
        } else {
            wantAngle = figure.getPreciseBodyRotation(partial) + 180.0 + FOLLOW_SHOULDER
            wantDistance = FOLLOW_DISTANCE
            wantHeight = FOLLOW_HEIGHT
            wantLook = STANDING_LOOK
        }
        val wantAnchor = if (seated) chair else at
        if (scene.angle.isNaN()) {
            scene.angle = wantAngle
            scene.distance = wantDistance
            scene.height = wantHeight
            scene.look = wantLook
            scene.anchor = wantAnchor
        } else if (seated) {
            scene.angle = wantAngle
            scene.distance = wantDistance
            scene.height = wantHeight
            scene.look = wantLook
            scene.anchor = wantAnchor
        } else {
            scene.angle += wrap(wantAngle - scene.angle) * ease(dt, ANGLE_RATE)
            scene.distance += (wantDistance - scene.distance) * ease(dt, DISTANCE_RATE)
            scene.height += (wantHeight - scene.height) * ease(dt, HEIGHT_RATE)
            scene.look += (wantLook - scene.look) * ease(dt, LOOK_RATE)
            scene.anchor = scene.anchor!!.lerp(wantAnchor, ease(dt, ANCHOR_RATE))
        }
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
        val safe = steady(scene, figure, target, eye, dt)
        val towards = target.subtract(safe)
        val flat = Math.sqrt(towards.x * towards.x + towards.z * towards.z)
        val yaw = Math.toDegrees(Math.atan2(-towards.x, towards.z))
        val pitch = -Math.toDegrees(Math.atan2(towards.y, flat))
        return doubleArrayOf(safe.x, safe.y, safe.z, yaw, pitch)
    }

    private fun cue(scene: PlayingScene, shot: Double) {
        fun once(bit: Int, at: Double, play: () -> Unit) {
            if (shot >= at && scene.cues and bit == 0) {
                scene.cues = scene.cues or bit
                play()
            }
        }
        val sounds = Minecraft.getInstance().soundManager
        once(1, 0.0) { sounds.play(SimpleSoundInstance.forUI(SoundEvents.BEACON_POWER_SELECT, 0.6f, 0.5f)) }
        once(2, SWOOP_AT) {
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_ATTACK_SWEEP, 0.55f, 1f))
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 0.7f, 0.5f))
        }
        once(4, FLASH_AT) {
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.WARDEN_SONIC_BOOM, 1.3f, 0.35f))
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.5f, 1f))
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.BEACON_ACTIVATE, 0.8f, 0.8f))
        }
        once(8, CLOSE_AT) {
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1f))
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.ILLUSIONER_CAST_SPELL, 1.3f, 0.4f))
        }
    }

    private fun heroFov(shot: Double): Double {
        val end = REVEAL_MILLIS / 1000.0
        return when {
            shot < SWOOP_AT -> 0.0
            shot < FLASH_AT -> 12.0 * smooth((shot - SWOOP_AT) / (FLASH_AT - SWOOP_AT))
            shot < FLASH_AT + 0.12 -> 12.0 + (-14.0 - 12.0) * smooth((shot - FLASH_AT) / 0.12)
            shot < FLASH_AT + 1.2 -> -14.0 + 8.0 * smooth((shot - FLASH_AT - 0.12) / 1.08)
            shot < CLOSE_AT -> -6.0
            shot < end - 0.5 -> -10.0
            else -> -10.0 * (1.0 - smooth(((shot - end + 0.5) / 0.5).coerceIn(0.0, 1.0)))
        }
    }

    private fun steady(scene: PlayingScene, figure: LivingEntity, target: Vec3, eye: Vec3, dt: Double): Vec3 {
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
