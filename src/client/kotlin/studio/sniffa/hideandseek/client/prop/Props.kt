package studio.sniffa.hideandseek.client.prop

import com.geckolib.constant.DataTickets
import com.geckolib.constant.dataticket.DataTicket
import com.geckolib.renderer.base.BoneSnapshots
import com.geckolib.renderer.GeoObjectRenderer
import com.geckolib.renderer.base.GeoRenderer
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer
import net.minecraft.client.renderer.SubmitNodeCollector
import com.geckolib.renderer.base.GeoRenderState
import com.geckolib.renderer.base.RenderPassInfo
import com.mojang.blaze3d.vertex.PoseStack
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.util.LightCoordsUtil
import net.minecraft.resources.Identifier
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.client.renderer.rendertype.RenderTypes
import org.slf4j.LoggerFactory
import org.joml.Vector3f
import net.minecraft.world.phys.Vec3
import studio.sniffa.hideandseek.client.seeker.radar.ScanPulse
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.prop.PropKind
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

object Props {

    private val LOGGER = LoggerFactory.getLogger("${HideAndSeek.MOD_ID}/props")

    private val standing = CopyOnWriteArrayList<Prop>()

    private val worn = ConcurrentHashMap<Pair<Int, String>, Prop>()

    private val LIGHT_SAMPLES = doubleArrayOf(0.5, 1.2, 1.9)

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

    private val renderer: GeoObjectRenderer<Prop, Prop, GeoRenderState.Impl> = PropRenderer()

    private class PropRenderer : GeoObjectRenderer<Prop, Prop, GeoRenderState.Impl>(PropModel()) {

        init {
            withRenderLayer(Glow(this))
        }

        override fun adjustRenderPose(pass: RenderPassInfo<GeoRenderState.Impl>) {
        }

        override fun addRenderData(animatable: Prop, relatedObject: Prop?, renderState: GeoRenderState.Impl, partialTick: Float) {
            renderState.addGeckolibData(DataTickets.TICK, animatable.age * TICKS_PER_SECOND)
            renderState.addGeckolibData(BLINK, ScanPulse.blink(animatable))
            renderState.addGeckolibData(OUTLINE_PASS, animatable.outlinePass)
            if (animatable.outlinePass) {
                renderState.addGeckolibData(DataTickets.RENDER_COLOR, animatable.kind.outline)
            }
        }

        override fun getRenderType(renderState: GeoRenderState.Impl, texture: Identifier): RenderType? =
            if (renderState.getOrDefaultGeckolibData(OUTLINE_PASS, false) == true) RenderTypes.outline(texture)
            else super.getRenderType(renderState, texture)

        override fun adjustModelBonesForRender(pass: RenderPassInfo<GeoRenderState.Impl>, snapshots: BoneSnapshots) {
            val blink = pass.renderState().getOrDefaultGeckolibData(BLINK, 0f) ?: 0f
            if (blink <= 0f) {
                return
            }
            val swell = 1f + NOSE_SWELL * blink
            snapshots.ifPresent(NOSE) { bone ->
                bone.setScale(bone.scaleX * swell, bone.scaleY * swell, bone.scaleZ * swell)
            }
        }
    }

    private class Glow(renderer: GeoRenderer<Prop, Prop, GeoRenderState.Impl>) :
        AutoGlowingGeoLayer<Prop, Prop, GeoRenderState.Impl>(renderer) {

        override fun submitRenderTask(pass: RenderPassInfo<GeoRenderState.Impl>, collector: SubmitNodeCollector) {
            if (pass.renderState().getOrDefaultGeckolibData(OUTLINE_PASS, false) == true) return
            if (PropModel.kindOf(pass.renderState()).glows) super.submitRenderTask(pass, collector)
        }
    }

    private const val TICKS_PER_SECOND = 20.0

    private const val RADAR_REACH = 1.6

    private const val NOSE_UP = 0.93f

    private const val NOSE_AHEAD = -0.73f

    private const val NOSE_SWELL = 0.9f

    private const val NOSE = "nose"

    private val BLINK: DataTicket<Float> = DataTicket.create("sniffa_prop_blink", Float::class.javaObjectType)

    private val OUTLINE_PASS: DataTicket<Boolean> = DataTicket.create("sniffa_prop_outline", Boolean::class.javaObjectType)

    @JvmStatic
    fun hidesWearer(entityId: Int): Boolean =
        worn.any { (key, prop) -> key.first == entityId && prop.kind.hidesWearer && prop.alive() }

    fun accept(kind: String, x: Double, y: Double, z: Double, yaw: Float, seconds: Int) {
        val known = PropKind.byId(kind)
        if (known == null) {
            LOGGER.warn("Server placed a prop this jar does not know: {}. Ignored.", kind)
            return
        }

        place(known, x, y, z, yaw, seconds.toDouble())
    }

    fun place(kind: PropKind, x: Double, y: Double, z: Double, yaw: Float, seconds: Double): Prop =
        Prop(kind, x, y, z, yaw, seconds).also { standing.add(it) }

    fun clear(kind: PropKind) {
        standing.removeIf { it.kind == kind }
    }

    fun wear(entityId: Int, kind: String, seconds: Int) {
        if (seconds <= 0) {
            worn[entityId to kind]?.endSoon()
            return
        }
        val known = PropKind.byId(kind)
        if (known == null) {
            LOGGER.warn("Server sent a disguise this jar does not know: {}. Ignored.", kind)
            return
        }
        worn[entityId to kind] = Prop(known, 0.0, 0.0, 0.0, 0f, seconds.toDouble())
    }

    fun radarNear(x: Double, y: Double, z: Double): Prop? =
        standing.filter { it.kind == PropKind.RADAR && it.alive() }
            .filter { abs(it.y - y) < RADAR_REACH && (it.x - x) * (it.x - x) + (it.z - z) * (it.z - z) < RADAR_REACH * RADAR_REACH }
            .minByOrNull { it.age }

    fun nose(prop: Prop): Vec3 {
        val offset = Vector3f(0f, NOSE_UP, NOSE_AHEAD).mul(prop.kind.scale).rotateY(Math.toRadians(-prop.yaw.toDouble()).toFloat())
        return Vec3(prop.x + offset.x, prop.y + offset.y, prop.z + offset.z)
    }

    fun forget() {
        standing.clear()
        worn.clear()
    }

    fun install() {
        LevelRenderEvents.COLLECT_SUBMITS.register { context ->
            draw(context.poseStack(), context)
        }
    }

    private fun draw(
        matrices: PoseStack,
        context: LevelRenderContext,
    ) {
        if (standing.isEmpty() && worn.isEmpty()) return

        standing.removeIf { !it.alive() }
        worn.values.removeIf { !it.alive() }
        if (standing.isEmpty() && worn.isEmpty()) return

        val client = Minecraft.getInstance()
        val level = client.level ?: return
        val view = client.gameRenderer.mainCamera()
        val camera = view.position()
        val partialTick = client.deltaTracker.getGameTimeDeltaPartialTick(false)

        val dressed = worn.mapNotNull { (key, prop) ->
            val wearer = level.getEntity(key.first) ?: return@mapNotNull null
            if (wearer.isRemoved) return@mapNotNull null
            if (prop.kind.trails) {
                trail(prop, wearer, partialTick)
                return@mapNotNull prop
            }
            if (wearer.isSpectator) return@mapNotNull null
            if (wearer === view.entity() && !view.isDetached) return@mapNotNull null
            follow(prop, wearer, partialTick)
            prop
        }

        for (prop in standing + dressed) {
            matrices.pushPose()

            matrices.translate(prop.x - camera.x, prop.y - camera.y, prop.z - camera.z)

            matrices.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-prop.yaw))
            matrices.scale(prop.kind.scale, prop.kind.scale, prop.kind.scale)

            val light = if (prop.kind.outline != 0) LightCoordsUtil.FULL_BRIGHT else lightAt(level, prop)
            renderer.performRenderPass(
                prop,
                prop,
                matrices,
                context.submitNodeCollector(),
                context.levelState().cameraRenderState,
                light,
                0f,
            )
            if (prop.kind.outline != 0) {
                prop.outlinePass = true
                try {
                    renderer.performRenderPass(
                        prop,
                        prop,
                        matrices,
                        context.submitNodeCollector(),
                        context.levelState().cameraRenderState,
                        light,
                        0f,
                    )
                } finally {
                    prop.outlinePass = false
                }
            }

            matrices.popPose()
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
    }

    private fun follow(prop: Prop, wearer: Entity, partialTick: Float) {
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

    private fun trail(prop: Prop, wearer: Entity, partialTick: Float) {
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

    private fun lightAt(level: net.minecraft.world.level.Level, prop: Prop): Int {
        var block = 0
        var sky = 0
        for (lift in LIGHT_SAMPLES) {
            val at = BlockPos.containing(prop.x, prop.y + lift, prop.z)
            block = maxOf(block, level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, at))
            sky = maxOf(sky, level.getBrightness(net.minecraft.world.level.LightLayer.SKY, at))
        }
        return LightCoordsUtil.pack(block, sky)
    }
}
