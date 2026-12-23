package studio.sniffa.hideandseek.client.cinema.scene.phone

import net.minecraft.client.Minecraft
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.phys.Vec3
import org.joml.Vector3f
import org.joml.Vector4f
import studio.sniffa.hideandseek.client.cinema.scene.SceneDirector
import studio.sniffa.hideandseek.client.light.lamp.Lanterns

object PhoneGlow {

    private const val GLOW_IN_SECONDS = 0.6f
    private const val GLOW_OUT_SECONDS = 0.3f
    private const val PHONE_UP = 1.25
    private const val PHONE_AHEAD = 0.42
    private const val GLOW_RANGE = 1.4f
    private const val GLOW_REACH = 0.9f
    private const val GLOW_OUTER = -0.2f
    private const val GLOW_INNER = 0.5f
    private const val GLOW_LIFT = 0.35f
    private const val GLOW_HAZE = 0.5f
    private val SCREEN = Vector3f(0.62f, 0.78f, 1f)
    private val CLIP = Vector3f(1f, 0.45f, 0.7f)

    fun draw() {
        if (SceneDirector.playing.isEmpty()) {
            return
        }
        val client = Minecraft.getInstance()
        val level = client.level ?: return
        val partial = client.deltaTracker.getGameTimeDeltaPartialTick(false)
        for (entityId in SceneDirector.playing.keys.toList()) {
            val (clip, time) = SceneDirector.seconds(entityId) ?: continue
            val strength = strength(time, clip.phoneGone)
            if (strength <= 0f) {
                continue
            }
            val figure = level.getEntity(entityId) as? LivingEntity ?: continue
            val yaw = Math.toRadians(figure.getPreciseBodyRotation(partial).toDouble())
            val aheadX = -Math.sin(yaw)
            val aheadZ = Math.cos(yaw)
            val at = figure.getPosition(partial)
            val phone = Vec3(at.x + aheadX * PHONE_AHEAD, at.y + PHONE_UP, at.z + aheadZ * PHONE_AHEAD)
            val axis = Vector3f((-aheadX * 0.55).toFloat(), 0.83f, (-aheadZ * 0.55).toFloat()).normalize()
            val clipMix = (0.5f + 0.5f * kotlin.math.sin(time * 2.3f)) * 0.35f
            val flicker = 0.88f + 0.12f * kotlin.math.sin(time * 11f) * kotlin.math.sin(time * 3.7f)
            val tint = Vector3f(SCREEN).lerp(CLIP, clipMix).mul(strength * flicker)
            Lanterns.spot(phone, axis, GLOW_RANGE, GLOW_OUTER, GLOW_INNER, GLOW_REACH,
                Vector4f(tint.x, tint.y, tint.z, 1f), GLOW_LIFT * strength, GLOW_HAZE * strength)
        }
    }

    private fun strength(time: Float, gone: Float): Float {
        if (time >= gone) {
            return 0f
        }
        val fadeIn = (time / GLOW_IN_SECONDS).coerceIn(0f, 1f)
        val fadeOut = ((gone - time) / GLOW_OUT_SECONDS).coerceIn(0f, 1f)
        return fadeIn * fadeOut
    }
}
