package studio.sniffa.hideandseek.client.light.lamp

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.pipeline.BindGroupLayout
import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.DepthStencilState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.platform.BlendFactor
import com.mojang.blaze3d.platform.CompareOp
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.textures.GpuTextureView
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.VertexFormat
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.world.entity.HumanoidArm
import net.minecraft.world.entity.player.Player
import net.minecraft.world.phys.Vec3
import org.joml.Matrix4f
import org.joml.Vector3f
import org.joml.Vector4f
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.render.QuadPass
import studio.sniffa.hideandseek.client.render.Samplers
import java.util.UUID
import kotlin.math.cos
import kotlin.math.sin

object Lanterns {

    private const val RANGE = 16f
    private const val FADE_IN_MILLIS = 400L
    private const val FADE_OUT_MILLIS = 900L
    private const val LIFT_GAIN = 1.5f
    private const val GLOW_GAIN = 0.55f
    private const val SOURCE_ABOVE_HAND = 0.75
    private const val HALO_SIZE = 0.42f
    private const val HALO_GAIN = 0.85f
    private const val HAND_SIDE = 0.36
    private const val HAND_AHEAD = 0.08
    private const val HAND_LOW = 0.38
    private val WARM = Vector3f(1f, 0.66f, 0.34f)

    private class Glow(val until: Long, val started: Long)

    private val glows = HashMap<UUID, Glow>()
    private var seenLevel: ClientLevel? = null
    private var screenQuad: GpuBuffer? = null

    private val ADDITIVE = BlendFunction(BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE)
    private val LIFT: RenderPipeline = screenPipeline("lantern_lift", BlendFunction(BlendFactor.DST_COLOR, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE))
    private val GLOW: RenderPipeline = screenPipeline("lantern_glow", ADDITIVE)
    private val HALO: RenderPipeline = pipeline("lantern_halo", "core/lanternhalo", ADDITIVE, DefaultVertexFormat.POSITION_TEX_COLOR)

    private fun screenPipeline(name: String, blend: BlendFunction): RenderPipeline = RenderPipeline.builder()
        .withLocation(HideAndSeek.id("pipeline/$name"))
        .withVertexShader(HideAndSeek.id("core/lanternscreen"))
        .withFragmentShader(HideAndSeek.id("core/lanternscreen"))
        .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.GLOBALS)
        .withBindGroupLayout(BindGroupLayout.builder().withSampler("DepthSampler").build())
        .withVertexBinding(0, DefaultVertexFormat.POSITION)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState(blend))
        .withCull(false)
        .build()

    private fun pipeline(name: String, shader: String, blend: BlendFunction, format: VertexFormat): RenderPipeline = RenderPipeline.builder()
        .withLocation(HideAndSeek.id("pipeline/$name"))
        .withVertexShader(HideAndSeek.id(shader))
        .withFragmentShader(HideAndSeek.id(shader))
        .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.GLOBALS)
        .withVertexBinding(0, format)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState(blend))
        .withCull(false)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .build()

    fun install() {
        RenderPipelines.register(LIFT)
        RenderPipelines.register(GLOW)
        RenderPipelines.register(HALO)
        ClientTickEvents.END_CLIENT_TICK.register { client -> tick(client) }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client -> client.execute { forget() } }
        LevelRenderEvents.END_MAIN.register(LevelRenderEvents.EndMain { draw() })
    }

    fun accept(uuid: String, millis: Int) {
        val id = runCatching { UUID.fromString(uuid) }.getOrNull() ?: return
        watchLevel(Minecraft.getInstance())
        glows.remove(id)
        if (millis <= 0) return
        val now = System.currentTimeMillis()
        glows[id] = Glow(now + millis, now)
    }

    fun forget() {
        glows.clear()
        seenLevel = null
    }

    private fun watchLevel(client: Minecraft) {
        val level = client.level
        if (level === seenLevel) return
        glows.clear()
        seenLevel = level
    }

    private fun tick(client: Minecraft) {
        watchLevel(client)
        if (glows.isEmpty()) return
        val now = System.currentTimeMillis()
        glows.values.removeIf { now >= it.until }
    }

    private fun own(player: Player): Boolean = player === Minecraft.getInstance().player

    private fun lampOf(player: Player, partial: Float): Vec3 {
        val at = player.getPosition(partial)
        val yaw = Math.toRadians(player.getPreciseBodyRotation(partial).toDouble())
        val side = if (player.mainArm == HumanoidArm.RIGHT) 1.0 else -1.0
        val handX = cos(yaw) * side
        val handZ = sin(yaw) * side
        val forwardX = -sin(yaw)
        val forwardZ = cos(yaw)
        return Vec3(at.x + handX * HAND_SIDE + forwardX * HAND_AHEAD, at.y + HAND_LOW, at.z + handZ * HAND_SIDE + forwardZ * HAND_AHEAD)
    }

    private fun strength(glow: Glow, now: Long): Float {
        val rise = ((now - glow.started) / FADE_IN_MILLIS.toFloat()).coerceIn(0f, 1f)
        val fall = ((glow.until - now) / FADE_OUT_MILLIS.toFloat()).coerceIn(0f, 1f)
        return rise * fall
    }

    private fun draw() {
        if (glows.isEmpty()) return
        val client = Minecraft.getInstance()
        val level = client.level ?: return
        val camera = client.gameRenderer.mainCamera()
        val eye = camera.position()
        val target = client.levelRenderer.weatherTarget() ?: client.gameRenderer.mainRenderTarget()
        val colour = target.colorTextureView ?: return
        val depth = target.depthTextureView ?: return
        val partial = client.deltaTracker.getGameTimeDeltaPartialTick(false)
        val now = System.currentTimeMillis()
        val firstPerson = client.options.cameraType.isFirstPerson
        val zeroToOne = if (RenderSystem.getDevice().deviceInfo.isZZeroToOne) 1f else 0f

        for ((id, glow) in glows) {
            val player = level.getPlayerByUUID(id) ?: continue
            val fade = strength(glow, now)
            if (fade <= 0.01f) continue
            val lamp = lampOf(player, partial)
            val source = lamp.add(0.0, SOURCE_ABOVE_HAND, 0.0)
            if (source.distanceTo(eye) > RANGE + client.options.renderDistance().get() * 16) continue
            val values = Matrix4f().zero()
            values.m00((source.x - eye.x).toFloat())
            values.m01((source.y - eye.y).toFloat())
            values.m02((source.z - eye.z).toFloat())
            values.m03(RANGE)
            values.m11(zeroToOne)
            val tint = Vector4f(WARM.x * fade, WARM.y * fade, WARM.z * fade, 1f)
            lit(LIFT, tint, Matrix4f(values).m10(LIFT_GAIN), colour, depth)
            lit(GLOW, tint, Matrix4f(values).m10(GLOW_GAIN), colour, depth)
            if (!(own(player) && firstPerson)) halo(lamp, eye, fade, colour, depth)
        }
    }

    fun spot(source: Vec3, axis: Vector3f, range: Float, outerCos: Float, innerCos: Float, reach: Float, tint: Vector4f, lift: Float, glow: Float) {
        val client = Minecraft.getInstance()
        val eye = client.gameRenderer.mainCamera().position()
        val target = client.levelRenderer.weatherTarget() ?: client.gameRenderer.mainRenderTarget()
        val colour = target.colorTextureView ?: return
        val depth = target.depthTextureView ?: return
        val zeroToOne = if (RenderSystem.getDevice().deviceInfo.isZZeroToOne) 1f else 0f
        val values = Matrix4f().zero()
        values.m00((source.x - eye.x).toFloat())
        values.m01((source.y - eye.y).toFloat())
        values.m02((source.z - eye.z).toFloat())
        values.m03(range)
        values.m11(zeroToOne)
        values.m12(innerCos)
        values.m13(reach)
        values.m20(axis.x)
        values.m21(axis.y)
        values.m22(axis.z)
        values.m23(outerCos)
        lit(LIFT, tint, Matrix4f(values).m10(lift), colour, depth)
        lit(GLOW, tint, Matrix4f(values).m10(glow), colour, depth)
    }

    private fun lit(pipeline: RenderPipeline, tint: Vector4f, values: Matrix4f, colour: GpuTextureView, depth: GpuTextureView) {
        val quad = screenQuad ?: buildScreenQuad().also { screenQuad = it }
        val transform = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), tint, Vector3f(), values)
        QuadPass.draw(
            "sniffa lantern",
            pipeline,
            colour,
            null,
            transform,
            quad.slice(),
            6,
            bind = { pass -> pass.bindTexture("DepthSampler", depth, Samplers.nearest) },
        )
    }

    private fun buildScreenQuad(): GpuBuffer {
        val format = DefaultVertexFormat.POSITION
        ByteBufferBuilder(format.vertexSize * 4).use { storage ->
            val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)
            builder.addVertex(-1f, -1f, 0f)
            builder.addVertex(1f, -1f, 0f)
            builder.addVertex(1f, 1f, 0f)
            builder.addVertex(-1f, 1f, 0f)
            builder.buildOrThrow().use { mesh ->
                return RenderSystem.getDevice().createBuffer({ "sniffa lantern screen" }, GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer())
            }
        }
    }

    private val CORNERS = arrayOf(floatArrayOf(-1f, -1f), floatArrayOf(1f, -1f), floatArrayOf(1f, 1f), floatArrayOf(-1f, 1f))

    private fun halo(lamp: Vec3, eye: Vec3, fade: Float, colour: GpuTextureView, depth: GpuTextureView) {
        val format = DefaultVertexFormat.POSITION_TEX_COLOR
        ByteBufferBuilder(format.vertexSize * 4).use { storage ->
            val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)
            val x = (lamp.x - eye.x).toFloat()
            val y = (lamp.y - eye.y).toFloat()
            val z = (lamp.z - eye.z).toFloat()
            for (corner in CORNERS) {
                builder.addVertex(x, y, z).setUv(corner[0] * HALO_SIZE, corner[1] * HALO_SIZE).setColor(WARM.x * fade * HALO_GAIN, WARM.y * fade * HALO_GAIN, WARM.z * fade * HALO_GAIN, 0.3f)
            }
            builder.buildOrThrow().use { built ->
                RenderSystem.getDevice().createBuffer({ "sniffa lantern halo" }, GpuBuffer.USAGE_VERTEX, built.vertexBuffer()).use { vertices ->
                    val transform = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), Vector4f(1f), Vector3f(), Matrix4f().zero().m00(48f).m01(64f))
                    QuadPass.draw("sniffa lantern halo", HALO, colour, depth, transform, vertices.slice(), 6)
                }
            }
        }
    }
}
