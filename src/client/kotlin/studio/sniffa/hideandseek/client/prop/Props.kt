package studio.sniffa.hideandseek.client.prop

import com.geckolib.renderer.GeoObjectRenderer
import com.geckolib.renderer.base.GeoRenderState
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Camera
import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import net.minecraft.util.LightCoordsUtil
import net.minecraft.world.level.Level
import net.minecraft.world.level.LightLayer
import net.minecraft.world.phys.Vec3
import org.joml.Vector3f
import org.slf4j.LoggerFactory
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.prop.render.PropRenderer
import studio.sniffa.hideandseek.prop.PropKind
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.abs

object Props {

    private val LOGGER = LoggerFactory.getLogger("${HideAndSeek.MOD_ID}/props")

    private val standing = CopyOnWriteArrayList<Prop>()

    private val worn = ConcurrentHashMap<Pair<Int, String>, Prop>()

    private val LIGHT_SAMPLES = doubleArrayOf(0.5, 1.2, 1.9)

    private val CARRIERS = PropKind.entries.filter { it.hidesWearer }.map { it.id }

    private const val DRAWN_WITHIN = 128.0

    private const val RADAR_REACH = 1.6

    private const val OWN_GLOW = 11

    private const val NOSE_UP = 0.59f

    private const val NOSE_AHEAD = -0.72f

    private val renderer: GeoObjectRenderer<Prop, Prop, GeoRenderState.Impl> = PropRenderer()

    @JvmStatic
    fun hidesWearer(entityId: Int): Boolean =
        !worn.isEmpty() && CARRIERS.any { worn[entityId to it]?.alive() == true }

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

        val dressed = dressed(level, view, partialTick)

        for (prop in standing + dressed) {
            if (camera.distanceToSqr(prop.x, prop.y, prop.z) > DRAWN_WITHIN * DRAWN_WITHIN) continue
            render(matrices, context, level, camera, prop)
        }
    }

    private fun dressed(level: Level, view: Camera, partialTick: Float): List<Prop> =
        worn.mapNotNull { (key, prop) ->
            val wearer = level.getEntity(key.first) ?: return@mapNotNull null
            if (wearer.isRemoved) return@mapNotNull null
            if (prop.kind.trails) {
                PropMotion.trail(prop, wearer, partialTick)
                return@mapNotNull prop
            }
            if (wearer.isSpectator) return@mapNotNull null
            if (wearer === view.entity() && !view.isDetached) return@mapNotNull null
            PropMotion.follow(prop, wearer, partialTick)
            prop
        }

    private fun render(matrices: PoseStack, context: LevelRenderContext, level: Level, camera: Vec3, prop: Prop) {
        matrices.pushPose()

        matrices.translate(prop.x - camera.x, prop.y - camera.y, prop.z - camera.z)

        matrices.mulPose(Axis.YP.rotationDegrees(-prop.yaw))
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

    private fun lightAt(level: Level, prop: Prop): Int {
        var block = if (prop.kind.glows) OWN_GLOW else 0
        var sky = 0
        for (lift in LIGHT_SAMPLES) {
            val at = BlockPos.containing(prop.x, prop.y + lift, prop.z)
            block = maxOf(block, level.getBrightness(LightLayer.BLOCK, at))
            sky = maxOf(sky, level.getBrightness(LightLayer.SKY, at))
        }
        return LightCoordsUtil.pack(block, sky)
    }
}
