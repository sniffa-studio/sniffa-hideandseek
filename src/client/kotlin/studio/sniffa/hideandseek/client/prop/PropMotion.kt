package studio.sniffa.hideandseek.client.prop

import net.minecraft.core.particles.ParticleTypes
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

object PropMotion {

    private const val HOP_HEIGHT = 0.22
    private const val HOP_PACE = 0.55f
    private const val MOVING_SPEED = 0.012
    private const val STILL_AFTER_NANOS = 250_000_000L
    private const val TURN_RATE = 6.0
    private const val TRAIL_BACK = 0.75
    private const val TRAIL_UP = 1.95
    private const val TRAIL_SIDE = 0.75
    private const val TRAIL_SWAY = 0.25
    private const val TRAIL_BOB = 0.08
    private const val TRAIL_CATCH_UP = 5.0
    private const val SPARKLE_NANOS = 70_000_000L
    private const val SPARKLE_SPREAD = 0.18
    private const val HEAD_TURN = 70f
    private const val HEAD_TILT = 45f

    fun follow(prop: Prop, wearer: Entity, partialTick: Float) {
        if (prop.kind.hidesWearer) {
            steer(prop, wearer, partialTick)
            return
        }
        val at = wearer.getPosition(partialTick)
        prop.x = at.x
        prop.y = at.y + hop(wearer, partialTick)
        prop.z = at.z
        val body = if (wearer is LivingEntity) lerpDegrees(wearer.yBodyRotO, wearer.yBodyRot, partialTick) else wearer.getYRot(partialTick)
        prop.yaw = body + 180f
    }

    fun trail(prop: Prop, wearer: Entity, partialTick: Float) {
        val at = wearer.getPosition(partialTick)
        val yaw = if (wearer is LivingEntity) lerpDegrees(wearer.yBodyRotO, wearer.yBodyRot, partialTick) else wearer.getYRot(partialTick)
        val radians = Math.toRadians(yaw.toDouble())
        val backX = sin(radians) * TRAIL_BACK
        val backZ = -cos(radians) * TRAIL_BACK
        val side = TRAIL_SIDE + sin(prop.age * 2.2) * TRAIL_SWAY
        val targetX = at.x + backX - cos(radians) * side
        val targetY = at.y + TRAIL_UP + sin(prop.age * 3.0) * TRAIL_BOB
        val targetZ = at.z + backZ - sin(radians) * side

        val now = System.nanoTime()
        if (!prop.placed) {
            prop.x = targetX
            prop.y = targetY
            prop.z = targetZ
            prop.placed = true
        } else {
            val seconds = ((now - prop.lastFrameNanos) / 1.0e9).coerceIn(0.0, 0.25)
            val share = 1.0 - exp(-seconds * TRAIL_CATCH_UP)
            prop.x += (targetX - prop.x) * share
            prop.y += (targetY - prop.y) * share
            prop.z += (targetZ - prop.z) * share
        }
        prop.lastFrameNanos = now
        prop.yaw = yaw + 180f
        if (now - prop.lastSparkleNanos > SPARKLE_NANOS) {
            prop.lastSparkleNanos = now
            val random = wearer.level().random
            wearer.level().addParticle(
                ParticleTypes.END_ROD,
                prop.x + (random.nextDouble() - 0.5) * SPARKLE_SPREAD,
                prop.y + 0.25 + (random.nextDouble() - 0.5) * SPARKLE_SPREAD,
                prop.z + (random.nextDouble() - 0.5) * SPARKLE_SPREAD,
                0.0, -0.015, 0.0,
            )
        }
    }

    private fun steer(prop: Prop, wearer: Entity, partialTick: Float) {
        val at = wearer.getPosition(partialTick)
        val now = System.nanoTime()
        val dt = if (prop.steeredAt == 0L) 0.0 else ((now - prop.steeredAt) / 1.0e9).coerceIn(0.0, 0.1)
        prop.steeredAt = now
        val stepX = wearer.x - wearer.xo
        val stepZ = wearer.z - wearer.zo
        val speed = Math.hypot(stepX, stepZ)
        if (speed > MOVING_SPEED) {
            prop.movedAt = now
        }
        prop.moving = now - prop.movedAt < STILL_AFTER_NANOS
        prop.x = at.x
        prop.y = at.y
        prop.z = at.z
        if (!prop.steered) {
            prop.steered = true
            prop.yaw = wearer.yRot + 180f
        }
        if (speed > MOVING_SPEED) {
            val heading = Math.toDegrees(kotlin.math.atan2(-stepX, stepZ)).toFloat() + 180f
            prop.yaw = lerpDegrees(prop.yaw, heading, (1.0 - exp(-dt * TURN_RATE)).toFloat())
        }
        if (wearer is LivingEntity) turnHead(prop, wearer, partialTick)
    }

    private fun turnHead(prop: Prop, wearer: LivingEntity, partialTick: Float) {
        val look = lerpDegrees(wearer.yHeadRotO, wearer.yHeadRot, partialTick)
        val turn = lerpDegrees(0f, look - (prop.yaw - 180f), 1f)
        if (abs(turn) > HEAD_TURN) {
            prop.yaw += turn - HEAD_TURN * kotlin.math.sign(turn)
        }
        prop.headYaw = turn.coerceIn(-HEAD_TURN, HEAD_TURN)
        prop.headPitch = wearer.getXRot(partialTick).coerceIn(-HEAD_TILT, HEAD_TILT)
    }

    private fun hop(wearer: Entity, partialTick: Float): Double {
        if (wearer !is LivingEntity) return 0.0
        val speed = wearer.walkAnimation.speed(partialTick).coerceIn(0f, 1f)
        if (speed < 0.01f) return 0.0
        return abs(sin(wearer.walkAnimation.position(partialTick) * HOP_PACE)) * speed * HOP_HEIGHT
    }

    private fun lerpDegrees(from: Float, to: Float, t: Float): Float {
        var delta = (to - from) % 360f
        if (delta >= 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        return from + delta * t
    }
}
