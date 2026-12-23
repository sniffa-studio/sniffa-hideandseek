package studio.sniffa.hideandseek.client.border

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.DepthStencilState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.platform.CompareOp
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.RenderPipelines
import studio.sniffa.hideandseek.HideAndSeek

object BorderPipeline {

    val RING: RenderPipeline = wall("border", "core/border", animated = true)

    val ZONE: RenderPipeline = wall("zone", "core/zonewall", animated = true)

    val SEAM: RenderPipeline = wall("seam", "core/borderseam", animated = true)

    val FROST: RenderPipeline = wall("frost", "core/borderfrost", animated = true)

    val AURORA: RenderPipeline = RenderPipeline.builder()
        .withLocation(HideAndSeek.id("pipeline/aurora"))
        .withVertexShader(HideAndSeek.id("core/aurora"))
        .withFragmentShader(HideAndSeek.id("core/aurora"))
        .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.GLOBALS)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState(BlendFunction.LIGHTNING))
        .withCull(false)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .build()

    private fun wall(name: String, fragment: String, animated: Boolean = false): RenderPipeline {
        val builder = RenderPipeline.builder()
            .withLocation(HideAndSeek.id("pipeline/$name"))
            .withVertexShader(HideAndSeek.id("core/border"))
            .withFragmentShader(HideAndSeek.id(fragment))
            .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)

        if (animated) {
            builder.withBindGroupLayout(BindGroupLayouts.GLOBALS)
        }

        return builder
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .build()
    }

    fun install() {
        RenderPipelines.register(RING)
        RenderPipelines.register(ZONE)
        RenderPipelines.register(SEAM)
        RenderPipelines.register(FROST)
        RenderPipelines.register(AURORA)
    }
}
