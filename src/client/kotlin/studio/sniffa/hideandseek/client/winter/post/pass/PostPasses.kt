package studio.sniffa.hideandseek.client.winter.post.pass

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.pipeline.BindGroupLayout
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.textures.GpuTextureView
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.RenderPipelines
import org.joml.Matrix4f
import org.joml.Vector3f
import org.joml.Vector4f
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.render.QuadPass
import studio.sniffa.hideandseek.client.render.Samplers

object PostPasses {

    private fun pipeline(name: String, fragment: String, samplers: List<String>, vertex: String = "winterpost"): RenderPipeline {
        val layout = BindGroupLayout.builder()
        samplers.forEach { layout.withSampler(it) }
        return RenderPipeline.builder()
            .withLocation(HideAndSeek.id("pipeline/$name"))
            .withVertexShader(HideAndSeek.id("core/$vertex"))
            .withFragmentShader(HideAndSeek.id("core/$fragment"))
            .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            .withBindGroupLayout(layout.build())
            .withVertexBinding(0, DefaultVertexFormat.POSITION)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withCull(false)
            .build()
    }

    val BRIGHT = pipeline("winter_bright", "winterbright", listOf("SourceSampler"))
    val BLUR = pipeline("winter_blur", "winterblur", listOf("SourceSampler"))
    val COMPOSITE = pipeline(
        "winter_composite", "wintercomposite",
        listOf("SceneSampler", "DepthSampler", "NearGlowSampler", "WideGlowSampler", "FocusSampler"),
        "wintercomposite",
    )

    private var quad: GpuBuffer? = null

    fun register() {
        RenderPipelines.register(BRIGHT)
        RenderPipelines.register(BLUR)
        RenderPipelines.register(COMPOSITE)
    }

    fun quad(): GpuBuffer = quad ?: ByteBufferBuilder(DefaultVertexFormat.POSITION.vertexSize * 4).use { storage ->
        val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION)
        builder.addVertex(-1f, -1f, 0f)
        builder.addVertex(1f, -1f, 0f)
        builder.addVertex(1f, 1f, 0f)
        builder.addVertex(-1f, 1f, 0f)
        builder.buildOrThrow().use { RenderSystem.getDevice().createBuffer({ "sniffa winter quad" }, GpuBuffer.USAGE_VERTEX, it.vertexBuffer()) }
    }.also { quad = it }

    fun pass(pipeline: RenderPipeline, output: GpuTextureView, inputs: Map<String, GpuTextureView>, parameters: Vector4f) {
        val transform = RenderSystem.getDynamicUniforms().writeTransform(Matrix4f(), parameters, Vector3f(), Matrix4f())
        QuadPass.draw(
            "sniffa winter pass",
            pipeline,
            output,
            null,
            transform,
            quad().slice(),
            6,
            bind = { pass ->
                inputs.forEach { (name, view) -> pass.bindTexture(name, view, Samplers.linear) }
            },
        )
    }
}
