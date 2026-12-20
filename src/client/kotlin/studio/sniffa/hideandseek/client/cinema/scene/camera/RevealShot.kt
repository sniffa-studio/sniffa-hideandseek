package studio.sniffa.hideandseek.client.cinema.scene.camera

import net.minecraft.client.Minecraft
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.phys.Vec3
import studio.sniffa.hideandseek.client.cinema.scene.PlayingScene
import studio.sniffa.hideandseek.client.cinema.scene.SceneDirector.REVEAL_MILLIS
import studio.sniffa.hideandseek.client.cinema.scene.SceneEasing.cubic
import studio.sniffa.hideandseek.client.cinema.scene.SceneEasing.smooth
import studio.sniffa.hideandseek.client.cinema.scene.SceneEasing.wrap

object RevealShot {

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
    private const val CLOSE_FROM = 0.95
    private const val CLOSE_TO = 0.78
    private const val CLOSE_EYE = 1.62

    @Volatile
    private var fovShift = 0f

    fun fovOffset(): Float = fovShift

    fun resetFov() {
        fovShift = 0f
    }

    fun frame(scene: PlayingScene, figure: LivingEntity, at: Vec3, revealFrom: Vec3, partial: Float): DoubleArray {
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
        val safe = CameraCollision.steady(scene, figure, head, eye, dt)
        val towards = head.subtract(safe)
        val flat = Math.sqrt(towards.x * towards.x + towards.z * towards.z)
        return doubleArrayOf(safe.x, safe.y, safe.z, Math.toDegrees(Math.atan2(-towards.x, towards.z)), -Math.toDegrees(Math.atan2(towards.y, flat)))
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
}
