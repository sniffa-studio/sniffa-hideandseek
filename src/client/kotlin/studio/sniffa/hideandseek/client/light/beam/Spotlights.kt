package studio.sniffa.hideandseek.client.light.beam

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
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
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.world.phys.Vec3
import org.joml.Matrix4f
import org.joml.Vector3f
import org.joml.Vector4f
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.math.Easing.smooth
import studio.sniffa.hideandseek.client.render.CameraSpace
import studio.sniffa.hideandseek.client.render.QuadPass

object Spotlights {

    private const val FADE_FROM = 150f
    private const val LENS_SIZE = 0.55f
    private const val LENS_PUSH = 0.18f
    private const val LENS_GAIN = 0.6f
    private const val LENS_RED = 1.0f
    private const val LENS_GREEN = 0.70f
    private const val LENS_BLUE = 0.36f

    private val ADDITIVE = BlendFunction(BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE)

    private val SHAFT: RenderPipeline = pipeline("spotlight_shaft", ADDITIVE, "core/spotbeam", DefaultVertexFormat.POSITION_TEX_COLOR)
    private val LENS: RenderPipeline = pipeline("spotlight_lens", ADDITIVE, "core/spotlens", DefaultVertexFormat.POSITION_TEX)

    private var lensQuad: GpuBuffer? = null

    private fun pipeline(name: String, blend: BlendFunction, shader: String, format: VertexFormat): RenderPipeline = RenderPipeline.builder()
        .withLocation(HideAndSeek.id("pipeline/$name"))
        .withVertexShader(HideAndSeek.id(shader))
        .withFragmentShader(HideAndSeek.id(shader))
        .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
        .withVertexBinding(0, format)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState(blend))
        .withCull(false)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .build()

    fun install() {
        RenderPipelines.register(SHAFT)
        RenderPipelines.register(LENS)
    }

    fun stageShaft(shaft: ShaftMesh, tint: Vector4f, gain: Float) {
        val client = Minecraft.getInstance()
        val camera = client.gameRenderer.mainCamera().position()
        val target = client.levelRenderer.weatherTarget() ?: client.gameRenderer.mainRenderTarget()
        val colour = target.colorTextureView ?: return
        val depth = target.depthTextureView ?: return
        val values = Matrix4f().zero().m00(gain).m01(FADE_FROM)
        pass(SHAFT, shaft.vertices, shaft.indexCount, offsetOf(shaft.beam, camera), tint, values, colour, depth)
        lens(shaft.beam, camera, colour, depth)
    }

    private fun offsetOf(beam: Beam, camera: Vec3): Vector3f =
        CameraSpace.offset(beam.x, beam.y, beam.z, camera)

    private fun lens(beam: Beam, camera: Vec3, colour: GpuTextureView, depth: GpuTextureView) {
        val offset = offsetOf(beam, camera)
        val distance = offset.length()
        if (distance < 1.0e-3f) return
        val facing = -(offset.x * beam.axis.x + offset.y * beam.axis.y + offset.z * beam.axis.z) / distance
        val strength = smooth(facing.coerceIn(0f, 1f))
        if (strength <= 0.01f) return
        val quad = lensQuad ?: buildLensQuad().also { lensQuad = it }
        val values = Matrix4f().zero().m00(LENS_SIZE).m01(LENS_PUSH)
        pass(LENS, quad, 6, offset, Vector4f(LENS_RED, LENS_GREEN, LENS_BLUE, strength * LENS_GAIN), values, colour, depth)
    }

    private fun buildLensQuad(): GpuBuffer {
        val format = DefaultVertexFormat.POSITION_TEX
        ByteBufferBuilder(format.vertexSize * 4).use { storage ->
            val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)
            builder.addVertex(0f, 0f, 0f).setUv(-1f, -1f)
            builder.addVertex(0f, 0f, 0f).setUv(1f, -1f)
            builder.addVertex(0f, 0f, 0f).setUv(1f, 1f)
            builder.addVertex(0f, 0f, 0f).setUv(-1f, 1f)
            builder.buildOrThrow().use { mesh ->
                return RenderSystem.getDevice().createBuffer({ "sniffa spotlight lens" }, GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer())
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
        val transform = RenderSystem.getDynamicUniforms().writeTransform(
            RenderSystem.getModelViewMatrixCopy(),
            tint,
            offset,
            values,
        )

        QuadPass.draw(
            "sniffa spotlight",
            pipeline,
            colour,
            depth,
            transform,
            vertices.slice(),
            indexCount,
        )
    }
}
