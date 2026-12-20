package studio.sniffa.hideandseek.client.voucher.glow

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.DepthStencilState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.platform.BlendFactor
import com.mojang.blaze3d.platform.CompareOp
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.RenderPipelines
import org.joml.Matrix4f
import org.joml.Vector3f
import org.joml.Vector4f
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.render.QuadPass

object VoucherPasses {

    private const val FADE_FROM = 22f
    private const val FADE_TO = 36f

    val HALO: RenderPipeline = RenderPipeline.builder()
        .withLocation(HideAndSeek.id("pipeline/voucher_halo"))
        .withVertexShader(HideAndSeek.id("core/voucherhalo"))
        .withFragmentShader(HideAndSeek.id("core/voucherhalo"))
        .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.GLOBALS)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState(BlendFunction(BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE)))
        .withCull(false)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .build()

    val GLINT: RenderPipeline = RenderPipeline.builder()
        .withLocation(HideAndSeek.id("pipeline/voucher_glint"))
        .withVertexShader(HideAndSeek.id("core/voucherglint"))
        .withFragmentShader(HideAndSeek.id("core/voucherglint"))
        .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.GLOBALS)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState(BlendFunction(BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE)))
        .withCull(false)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .build()

    val SPARKLES: RenderPipeline = RenderPipeline.builder()
        .withLocation(HideAndSeek.id("pipeline/voucher_sparkle"))
        .withVertexShader(HideAndSeek.id("core/vouchersparkle"))
        .withFragmentShader(HideAndSeek.id("core/vouchersparkle"))
        .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState(BlendFunction(BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE)))
        .withCull(false)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .build()

    val CORNERS = arrayOf(floatArrayOf(-1f, -1f), floatArrayOf(1f, -1f), floatArrayOf(1f, 1f), floatArrayOf(-1f, 1f))

    fun register() {
        RenderPipelines.register(HALO)
        RenderPipelines.register(SPARKLES)
        RenderPipelines.register(GLINT)
    }

    fun quad(builder: BufferBuilder, x: Float, y: Float, z: Float, size: Float, r: Float, g: Float, b: Float, strength: Float) {
        for (corner in CORNERS) {
            builder.addVertex(x, y, z).setUv(corner[0] * size, corner[1] * size).setColor(r, g, b, strength.coerceIn(0f, 1f))
        }
    }

    fun pass(client: Minecraft, pipeline: RenderPipeline, vertices: GpuBuffer, indexCount: Int) {
        val target = client.levelRenderer.weatherTarget() ?: client.gameRenderer.mainRenderTarget()
        val colour = target.colorTextureView ?: return
        val depth = target.depthTextureView ?: return
        val values = Matrix4f().zero().m00(FADE_FROM).m01(FADE_TO)
        val transform = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), Vector4f(1f), Vector3f(), values)
        QuadPass.draw(
            "sniffa voucher halos",
            pipeline,
            colour,
            depth,
            transform,
            vertices.slice(),
            indexCount,
        )
    }
}
