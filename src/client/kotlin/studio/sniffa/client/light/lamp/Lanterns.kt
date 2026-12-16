package studio.sniffa.client.light.lamp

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
import studio.sniffa.Hideandseek
import studio.sniffa.client.light.beam.Beam
import studio.sniffa.client.render.CameraSpace
import studio.sniffa.client.render.QuadPass
import studio.sniffa.client.render.Samplers
import java.util.UUID
import kotlin.math.cos
import kotlin.math.sin

object Lanterns {

    private const val RANGE = 16.0
    private const val OWN_RAYS = 9_000
    private const val OTHER_RAYS = 4_000
    private const val RAYS_PER_TICK = 13_000
    private const val RETRACE_MOVE = 0.35
    private const val SWAP_MILLIS = 160f
    private const val RETRACE_TICKS = 10
    private const val FADE_IN_MILLIS = 400L
    private const val FADE_OUT_MILLIS = 900L
    private const val LIFT_GAIN = 3.0f
    private const val GLOW_GAIN = 0.28f
    private const val HALO_SIZE = 0.42f
    private const val HALO_GAIN = 0.85f
    private const val HAND_SIDE = 0.36
    private const val HAND_AHEAD = 0.08
    private const val HAND_LOW = 0.38
    private const val WHOLE_SPHERE = -1.0
    private val UP = Vector3f(0f, 1f, 0f)
    private val WARM = Vector3f(1f, 0.74f, 0.42f)

    private class Glow(val until: Long, val started: Long) {
        var mesh: LitMesh? = null
        var previous: LitMesh? = null
        var swappedAt = 0L
        var tracing: LitFaces? = null
        var tracedFrom: Vec3? = null
        var age = 0

        fun close() {
            mesh?.close()
            mesh = null
            previous?.close()
            previous = null
            tracing = null
            tracedFrom = null
        }
    }

    private val glows = HashMap<UUID, Glow>()
    private var seenLevel: ClientLevel? = null

    private val ADDITIVE = BlendFunction(BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE)
    private val LIFT: RenderPipeline = surfacePipeline("lantern_lift", BlendFunction(BlendFactor.DST_COLOR, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE))
    private val GLOW: RenderPipeline = surfacePipeline("lantern_glow", ADDITIVE)
    private val HALO: RenderPipeline = pipeline("lantern_halo", "core/lanternhalo", ADDITIVE, DefaultVertexFormat.POSITION_TEX_COLOR)

    private fun pipeline(name: String, shader: String, blend: BlendFunction, format: VertexFormat): RenderPipeline = RenderPipeline.builder()
        .withLocation(Hideandseek.id("pipeline/$name"))
        .withVertexShader(Hideandseek.id(shader))
        .withFragmentShader(Hideandseek.id(shader))
        .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.GLOBALS)
        .withVertexBinding(0, format)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState(blend))
        .withCull(false)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .build()

    private fun surfacePipeline(name: String, blend: BlendFunction): RenderPipeline = RenderPipeline.builder()
        .withLocation(Hideandseek.id("pipeline/$name"))
        .withVertexShader(Hideandseek.id("core/lanternlight"))
        .withFragmentShader(Hideandseek.id("core/lanternlight"))
        .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.GLOBALS)
        .withBindGroupLayout(BindGroupLayout.builder().withSampler("DepthSampler").build())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState(blend))
        .withCull(false)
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
        glows.remove(id)?.close()
        if (millis <= 0) return
        val now = System.currentTimeMillis()
        glows[id] = Glow(now + millis, now)
    }

    fun forget() {
        glows.values.forEach { it.close() }
        glows.clear()
        seenLevel = null
    }

    private fun watchLevel(client: Minecraft) {
        val level = client.level
        if (level === seenLevel) return
        glows.values.forEach { it.close() }
        glows.clear()
        seenLevel = level
    }

    private fun tick(client: Minecraft) {
        watchLevel(client)
        val level = client.level
        if (level == null || glows.isEmpty()) return
        val now = System.currentTimeMillis()
        val over = glows.filterValues { now >= it.until }.keys
        for (id in over) glows.remove(id)?.close()
        var budget = RAYS_PER_TICK
        for ((id, glow) in glows) {
            val player = level.getPlayerByUUID(id)
            if (player == null) {
                glow.close()
                continue
            }
            glow.age++
            val lamp = lampOf(player, 1f)
            val tracing = glow.tracing ?: if (due(glow, lamp)) {
                LitFaces(Beam(lamp.x, lamp.y, lamp.z, UP), RANGE, WHOLE_SPHERE, if (own(player)) OWN_RAYS else OTHER_RAYS).also {
                    glow.tracing = it
                    glow.tracedFrom = lamp
                }
            } else {
                continue
            }
            if (budget <= 0) continue
            budget -= tracing.trace(level, budget)
            if (tracing.done) {
                val from = glow.tracedFrom ?: lamp
                val fresh = LitMesh.build(level, Beam(from.x, from.y, from.z, UP), tracing.faces)
                glow.previous?.close()
                glow.previous = glow.mesh
                glow.mesh = fresh
                glow.swappedAt = now
                glow.tracing = null
            }
        }
    }

    private fun due(glow: Glow, lamp: Vec3): Boolean {
        val last = glow.tracedFrom ?: return true
        return glow.mesh == null || last.distanceTo(lamp) >= RETRACE_MOVE || glow.age % RETRACE_TICKS == 0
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

        for ((id, glow) in glows) {
            val player = level.getPlayerByUUID(id) ?: continue
            val fade = strength(glow, now)
            if (fade <= 0.01f) continue
            val lamp = lampOf(player, partial)
            val blend = ((now - glow.swappedAt) / SWAP_MILLIS).coerceIn(0f, 1f)
            if (blend >= 1f) {
                glow.previous?.close()
                glow.previous = null
            }
            glow.previous?.let { surface(it, lamp, eye, fade * (1f - blend), colour, depth) }
            glow.mesh?.let { surface(it, lamp, eye, fade * if (glow.previous == null) 1f else blend, colour, depth) }
            if (!(own(player) && firstPerson)) halo(lamp, eye, fade, colour, depth)
        }
    }

    private fun surface(mesh: LitMesh, lamp: Vec3, eye: Vec3, strength: Float, colour: GpuTextureView, depth: GpuTextureView) {
        if (strength <= 0.01f) return
        val origin = mesh.beam
        val offset = CameraSpace.offset(origin.x, origin.y, origin.z, eye)
        val values = Matrix4f().zero()
        values.m00((lamp.x - origin.x).toFloat())
        values.m01((lamp.y - origin.y).toFloat())
        values.m02((lamp.z - origin.z).toFloat())
        values.m03(RANGE.toFloat())
        val tint = Vector4f(WARM.x * strength, WARM.y * strength, WARM.z * strength, 1f)
        lit(LIFT, mesh, offset, tint, Matrix4f(values).m10(LIFT_GAIN), colour, depth)
        lit(GLOW, mesh, offset, tint, Matrix4f(values).m10(GLOW_GAIN), colour, depth)
    }

    private fun lit(pipeline: RenderPipeline, mesh: LitMesh, offset: Vector3f, tint: Vector4f, values: Matrix4f, colour: GpuTextureView, depth: GpuTextureView) {
        val transform = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), tint, offset, values)
        QuadPass.draw(
            "sniffa lantern",
            pipeline,
            colour,
            null,
            transform,
            mesh.vertices.slice(),
            mesh.indexCount,
            bind = { pass -> pass.bindTexture("DepthSampler", depth, Samplers.nearest) },
        )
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
                    pass(HALO, vertices, 6, Vector3f(), Vector4f(1f), Matrix4f().zero().m00(48f).m01(64f), colour, depth)
                }
            }
        }
    }

    private fun pass(
        pipeline: RenderPipeline,
        vertices: GpuBuffer,
        indexCount: Int,
        offset: Vector3f,
        tint: Vector4f,
        values: Matrix4f,
        colour: GpuTextureView,
        depth: GpuTextureView,
    ) {
        val transform = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), tint, offset, values)
        QuadPass.draw(
            "sniffa lantern",
            pipeline,
            colour,
            depth,
            transform,
            vertices.slice(),
            indexCount,
        )
    }
}
