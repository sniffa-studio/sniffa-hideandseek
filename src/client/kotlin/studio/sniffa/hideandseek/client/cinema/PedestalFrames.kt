package studio.sniffa.hideandseek.client.cinema

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.DepthStencilState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.platform.CompareOp
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.world.phys.Vec3
import org.joml.Matrix4f
import org.joml.Vector4f
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.render.CameraSpace
import studio.sniffa.hideandseek.client.render.QuadPass

object PedestalFrames {

    private const val HALF = 1.52f
    private const val BELOW = -0.01f
    private const val ABOVE = 0.34f
    private const val BOOT_BEFORE_MILLIS = 750L
    private const val BOOT_MILLIS = 700L
    private const val PULSE_MILLIS = 900L
    private const val FADE_MILLIS = 450L

    val SEEKER_RED = Vector4f(1f, 0.16f, 0.2f, 1f)
    val PLACE_TINTS = listOf(
        Vector4f(1f, 0.74f, 0.22f, 1f),
        Vector4f(0.78f, 0.86f, 1f, 1f),
        Vector4f(0.95f, 0.5f, 0.24f, 1f),
    )

    private val PIPELINE: RenderPipeline = RenderPipeline.builder()
        .withLocation(HideAndSeek.id("pipeline/seeker_frame"))
        .withVertexShader(HideAndSeek.id("core/hologram"))
        .withFragmentShader(HideAndSeek.id("core/hologram"))
        .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.GLOBALS)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState(BlendFunction.LIGHTNING))
        .withCull(false)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .build()

    class Frame(val centre: Vec3, val tint: Vector4f, val reveal: Long)

    private class Show(val frames: List<Frame>, val startedAt: Long, val length: Long)

    @Volatile
    private var show: Show? = null

    private var mesh: GpuBuffer? = null

    fun install() {
        RenderPipelines.register(PIPELINE)
        ClientPlayConnectionEvents.DISCONNECT.register { _, client -> client.execute { show = null } }
        LevelRenderEvents.END_MAIN.register(LevelRenderEvents.EndMain { draw() })
    }

    fun begin(frames: List<Frame>, length: Long) {
        show = Show(frames, System.currentTimeMillis(), length)
    }

    fun stop() {
        show = null
    }

    private fun draw() {
        val current = show ?: return
        val now = System.currentTimeMillis() - current.startedAt
        if (now > current.length) {
            show = null
            return
        }
        val fade = ((current.length - now) / FADE_MILLIS.toFloat()).coerceIn(0f, 1f)
        val client = Minecraft.getInstance()
        val camera = client.gameRenderer.mainCamera().position()
        val target = client.levelRenderer.weatherTarget() ?: client.gameRenderer.mainRenderTarget()
        val colour = target.colorTextureView ?: return
        val depth = target.depthTextureView ?: return
        for (frame in current.frames) {
            val bootFrom = frame.reveal - BOOT_BEFORE_MILLIS
            if (now < bootFrom) continue
            val boot = ((now - bootFrom) / BOOT_MILLIS.toFloat()).coerceIn(0f, 1f)
            val pulse = if (now < frame.reveal) 0f else (1f - (now - frame.reveal) / PULSE_MILLIS.toFloat()).coerceIn(0f, 1f)
            val vertices = mesh ?: build().also { mesh = it }
            val values = Matrix4f().zero()
                .m00(boot)
                .m01(pulse * pulse)
                .m02(HALF * 8f)
                .m03(fade)
                .m10(BELOW + ABOVE)
            val uniforms = QuadPass.uniforms(colour = frame.tint, offset = CameraSpace.offset(frame.centre, camera), values = values)
            QuadPass.draw("sniffa pedestal frame", PIPELINE, colour, depth, uniforms, vertices.slice(), 4 * 6)
        }
    }

    private fun build(): GpuBuffer {
        val format = DefaultVertexFormat.POSITION_TEX
        val height = BELOW + ABOVE
        val corners = listOf(-HALF to -HALF, HALF to -HALF, HALF to HALF, -HALF to HALF)
        ByteBufferBuilder(format.vertexSize * 16).use { storage ->
            val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)
            var along = 0f
            for (side in corners.indices) {
                val (x0, z0) = corners[side]
                val (x1, z1) = corners[(side + 1) % corners.size]
                val next = along + HALF * 2f
                builder.addVertex(x0, -BELOW, z0).setUv(along, 0f)
                builder.addVertex(x1, -BELOW, z1).setUv(next, 0f)
                builder.addVertex(x1, ABOVE, z1).setUv(next, height)
                builder.addVertex(x0, ABOVE, z0).setUv(along, height)
                along = next
            }
            builder.buildOrThrow().use { built ->
                return RenderSystem.getDevice().createBuffer({ "sniffa seeker frame" }, GpuBuffer.USAGE_VERTEX, built.vertexBuffer())
            }
        }
    }
}
