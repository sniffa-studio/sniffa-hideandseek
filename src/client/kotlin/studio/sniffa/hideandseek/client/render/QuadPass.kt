package studio.sniffa.hideandseek.client.render

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBufferSlice
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.systems.CommandEncoder
import com.mojang.blaze3d.systems.RenderPass
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.textures.GpuTextureView
import org.joml.Matrix4f
import org.joml.Vector3f
import org.joml.Vector4f
import java.util.Optional
import java.util.OptionalDouble

object QuadPass {

    fun uniforms(
        modelView: Matrix4f = RenderSystem.getModelViewMatrixCopy(),
        colour: Vector4f = Vector4f(1f),
        offset: Vector3f = Vector3f(),
        values: Matrix4f = Matrix4f(),
    ): GpuBufferSlice = RenderSystem.getDynamicUniforms().writeTransform(modelView, colour, offset, values)

    fun draw(
        label: String,
        pipeline: RenderPipeline,
        target: GpuTextureView,
        depth: GpuTextureView?,
        uniforms: GpuBufferSlice,
        vertices: GpuBufferSlice,
        indexCount: Int,
        encoder: CommandEncoder = RenderSystem.getDevice().createCommandEncoder(),
        bind: (RenderPass) -> Unit = {},
    ) {
        val indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS)
        val indexBuffer = indices.getBuffer(indexCount)
        val pass = if (depth == null) {
            encoder.createRenderPass({ label }, target, Optional.empty())
        } else {
            encoder.createRenderPass({ label }, target, Optional.empty(), depth, OptionalDouble.empty())
        }
        pass.use {
            it.setPipeline(pipeline)
            RenderSystem.bindDefaultUniforms(it)
            it.setUniform(UNIFORMS, uniforms)
            bind(it)
            it.setIndexBuffer(indexBuffer, indices.type())
            it.setVertexBuffer(0, vertices)
            it.drawIndexed(indexCount, 1, 0, 0, 0)
        }
    }

    private const val UNIFORMS = "DynamicTransforms"
}
