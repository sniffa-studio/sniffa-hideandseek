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
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.world.phys.Vec3
import org.joml.Matrix4f
import org.joml.Vector3f
import org.joml.Vector4f
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.render.QuadPass
import studio.sniffa.hideandseek.client.render.Samplers

object LanternPasses {

    private const val HALO_SIZE = 0.42f
    private const val HALO_GAIN = 0.85f

    private var screenQuad: GpuBuffer? = null

    private val ADDITIVE = BlendFunction(BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE)
    val LIFT: RenderPipeline = screenPipeline("lantern_lift", BlendFunction(BlendFactor.DST_COLOR, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE))
    val GLOW: RenderPipeline = screenPipeline("lantern_glow", ADDITIVE)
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

    fun register() {
        RenderPipelines.register(LIFT)
        RenderPipelines.register(GLOW)
        RenderPipelines.register(HALO)
    }

    fun lit(pipeline: RenderPipeline, tint: Vector4f, values: Matrix4f, colour: GpuTextureView, depth: GpuTextureView) {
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

    fun halo(lamp: Vec3, eye: Vec3, warm: Vector3f, fade: Float, colour: GpuTextureView, depth: GpuTextureView) {
        val format = DefaultVertexFormat.POSITION_TEX_COLOR
        ByteBufferBuilder(format.vertexSize * 4).use { storage ->
            val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)
            val x = (lamp.x - eye.x).toFloat()
            val y = (lamp.y - eye.y).toFloat()
            val z = (lamp.z - eye.z).toFloat()
            for (corner in CORNERS) {
                builder.addVertex(x, y, z).setUv(corner[0] * HALO_SIZE, corner[1] * HALO_SIZE).setColor(warm.x * fade * HALO_GAIN, warm.y * fade * HALO_GAIN, warm.z * fade * HALO_GAIN, 0.3f)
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
