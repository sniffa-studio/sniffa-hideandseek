package studio.sniffa.client.cinema

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.pipeline.BindGroupLayout
import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.DepthStencilState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.platform.CompareOp
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.resources.Identifier
import org.joml.Matrix4f
import org.joml.Vector3f
import org.joml.Vector4f
import studio.sniffa.Hideandseek
import studio.sniffa.client.render.QuadPass
import kotlin.math.sin

object HeartBubble {

    private const val SIZE = 0.75f
    private const val ABOVE_EYES = 1.15
    private const val SIDE = 0.5
    private const val BEHIND = 0.35
    private const val POP_SECONDS = 0.35f
    private const val OVERSHOOT = 0.18f
    private const val PULSE = 0.05f
    private const val PULSE_RATE = 5.5f

    private val TEXTURE: Identifier = Hideandseek.id("textures/cinema/heartbreak_bubble.png")

    private val PIPELINE: RenderPipeline = RenderPipeline.builder()
        .withLocation(Hideandseek.id("pipeline/heartbubble"))
        .withVertexShader(Hideandseek.id("core/heartbubble"))
        .withFragmentShader(Hideandseek.id("core/heartbubble"))
        .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
        .withBindGroupLayout(BindGroupLayout.builder().withSampler("BubbleSampler").build())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
        .withCull(false)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .build()

    fun install() {
        RenderPipelines.register(PIPELINE)
        LevelRenderEvents.END_MAIN.register(LevelRenderEvents.EndMain { draw() })
    }

    private fun draw() {
        val bubbles = SeekerScene.bubbles()
        if (bubbles.isEmpty()) return
        val client = Minecraft.getInstance()
        val view = client.gameRenderer.mainCamera()
        val camera = view.position()
        val left = view.leftVector()
        val up = view.upVector()
        val format = DefaultVertexFormat.POSITION_TEX_COLOR
        ByteBufferBuilder(format.vertexSize * 4 * bubbles.size).use { storage ->
            val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)
            for (bubble in bubbles) {
                val pop = (bubble.shown / POP_SECONDS).coerceIn(0f, 1f)
                val grow = if (pop < 1f) pop * (1f + OVERSHOOT * sin(pop * Math.PI.toFloat())) else 1f
                val beat = 1f + PULSE * sin(bubble.shown * PULSE_RATE)
                val h = SIZE * grow * beat / 2f
                val yaw = Math.toRadians(bubble.yaw.toDouble())
                val forwardX = -Math.sin(yaw)
                val forwardZ = Math.cos(yaw)
                val x = (bubble.x - camera.x - forwardX * BEHIND - forwardZ * SIDE).toFloat()
                val y = (bubble.y + ABOVE_EYES - camera.y).toFloat()
                val z = (bubble.z - camera.z - forwardZ * BEHIND + forwardX * SIDE).toFloat()
                val lx = left.x() * h; val ly = left.y() * h; val lz = left.z() * h
                val ux = up.x() * h; val uy = up.y() * h; val uz = up.z() * h
                builder.addVertex(x + lx - ux, y + ly - uy, z + lz - uz).setUv(0f, 1f).setColor(1f, 1f, 1f, bubble.fade)
                builder.addVertex(x - lx - ux, y - ly - uy, z - lz - uz).setUv(1f, 1f).setColor(1f, 1f, 1f, bubble.fade)
                builder.addVertex(x - lx + ux, y - ly + uy, z - lz + uz).setUv(1f, 0f).setColor(1f, 1f, 1f, bubble.fade)
                builder.addVertex(x + lx + ux, y + ly + uy, z + lz + uz).setUv(0f, 0f).setColor(1f, 1f, 1f, bubble.fade)
            }
            builder.buildOrThrow().use { mesh ->
                RenderSystem.getDevice().createBuffer({ "sniffa heart bubble" }, GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer()).use { vertices ->
                    pass(vertices, bubbles.size * 6)
                }
            }
        }
    }

    private fun pass(vertices: GpuBuffer, indexCount: Int) {
        val client = Minecraft.getInstance()
        val target = client.gameRenderer.mainRenderTarget()
        val colour = target.colorTextureView ?: return
        val depth = target.depthTextureView ?: return
        val texture = client.textureManager.getTexture(TEXTURE)
        val transform = RenderSystem.getDynamicUniforms().writeTransform(
            RenderSystem.getModelViewMatrixCopy(), Vector4f(1f, 1f, 1f, 1f), Vector3f(), Matrix4f())
        QuadPass.draw(
            "sniffa heart bubble",
            PIPELINE,
            colour,
            depth,
            transform,
            vertices.slice(),
            indexCount,
            bind = { pass -> pass.bindTexture("BubbleSampler", texture.textureView, texture.sampler) },
        )
    }
}
