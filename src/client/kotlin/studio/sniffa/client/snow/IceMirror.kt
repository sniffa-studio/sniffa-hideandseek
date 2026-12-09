package studio.sniffa.client.snow

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.pipeline.BindGroupLayout
import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.textures.AddressMode
import com.mojang.blaze3d.textures.FilterMode
import com.mojang.blaze3d.textures.GpuSampler
import com.mojang.blaze3d.textures.GpuTexture
import com.mojang.blaze3d.textures.GpuTextureView
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.core.BlockPos
import net.minecraft.world.attribute.EnvironmentAttributes
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.levelgen.Heightmap
import org.joml.Matrix4f
import org.joml.Vector3f
import org.joml.Vector4f
import studio.sniffa.Hideandseek
import java.util.Optional
import java.util.OptionalDouble

object IceMirror {

    private const val REACH = 56
    private const val SCAN_EVERY_TICKS = 20
    private const val RESCAN_MOVE = 6.0
    private const val LIFT = 0.002f

    private val PIPELINE: RenderPipeline = RenderPipeline.builder()
        .withLocation(Hideandseek.id("pipeline/ice_mirror"))
        .withVertexShader(Hideandseek.id("core/icemirror"))
        .withFragmentShader(Hideandseek.id("core/icemirror"))
        .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.GLOBALS)
        .withBindGroupLayout(BindGroupLayout.builder().withSampler("SceneSampler").withSampler("DepthSampler").build())
        .withVertexBinding(0, DefaultVertexFormat.POSITION)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
        .withCull(false)
        .build()

    private class Batch(val originX: Int, val originY: Int, val originZ: Int, val vertices: GpuBuffer, val quads: Int) : AutoCloseable {
        override fun close() = vertices.close()
    }

    private var batch: Batch? = null
    private var ticks = 0
    private var scannedAt: net.minecraft.world.phys.Vec3? = null

    private var copy: GpuTexture? = null
    private var copyView: GpuTextureView? = null
    private var sampler: GpuSampler? = null
    private var nearest: GpuSampler? = null

    fun install() {
        RenderPipelines.register(PIPELINE)
        ClientTickEvents.END_CLIENT_TICK.register { client -> tick(client) }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client -> client.execute { forget() } }
        LevelRenderEvents.END_MAIN.register(LevelRenderEvents.EndMain { draw() })
    }

    private fun forget() {
        batch?.close()
        batch = null
        scannedAt = null
    }

    private fun isIce(state: BlockState): Boolean =
        state.`is`(Blocks.PACKED_ICE) || state.`is`(Blocks.BLUE_ICE) || state.`is`(Blocks.ICE)

    private fun tick(client: Minecraft) {
        val level = client.level
        if (level == null || WinterPost.quality == WinterPost.Quality.OFF) {
            forget()
            return
        }
        if (++ticks % SCAN_EVERY_TICKS != 0) return
        val camera = client.gameRenderer.mainCamera().position()
        val last = scannedAt
        if (last != null && last.distanceTo(camera) < RESCAN_MOVE) return
        scannedAt = camera
        batch?.close()
        batch = build(level, BlockPos.containing(camera.x, camera.y, camera.z))
    }

    private fun build(level: ClientLevel, origin: BlockPos): Batch? {
        val tops = ArrayList<BlockPos>()
        val pos = BlockPos.MutableBlockPos()
        for (x in origin.x - REACH..origin.x + REACH) for (z in origin.z - REACH..origin.z + REACH) {
            val dx = x - origin.x
            val dz = z - origin.z
            if (dx * dx + dz * dz > REACH * REACH) continue
            if (!level.hasChunk(x shr 4, z shr 4)) continue
            val top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1
            pos.set(x, top, z)
            if (isIce(level.getBlockState(pos))) tops.add(pos.immutable())
        }
        if (tops.isEmpty()) return null
        val format = DefaultVertexFormat.POSITION
        return ByteBufferBuilder(format.vertexSize * 4 * tops.size).use { storage ->
            val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)
            for (top in tops) {
                val x = (top.x - origin.x).toFloat()
                val y = (top.y + 1 - origin.y).toFloat() + LIFT
                val z = (top.z - origin.z).toFloat()
                builder.addVertex(x, y, z)
                builder.addVertex(x, y, z + 1f)
                builder.addVertex(x + 1f, y, z + 1f)
                builder.addVertex(x + 1f, y, z)
            }
            builder.buildOrThrow().use { mesh ->
                Batch(origin.x, origin.y, origin.z,
                    RenderSystem.getDevice().createBuffer({ "sniffa ice mirror" }, GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer()),
                    tops.size)
            }
        }
    }

    private fun sampler(): GpuSampler = sampler ?: RenderSystem.getDevice().createSampler(
        AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, 1, OptionalDouble.empty(),
    ).also { sampler = it }

    private fun nearest(): GpuSampler = nearest ?: RenderSystem.getDevice().createSampler(
        AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.NEAREST, FilterMode.NEAREST, 1, OptionalDouble.empty(),
    ).also { nearest = it }

    private fun copyOf(source: GpuTexture): GpuTextureView {
        val current = copy
        if (current != null && current.getWidth(0) == source.getWidth(0) && current.getHeight(0) == source.getHeight(0) && current.format == source.format) {
            return copyView!!
        }
        copyView?.close()
        current?.close()
        val device = RenderSystem.getDevice()
        val fresh = device.createTexture({ "sniffa ice scene" }, GpuTexture.USAGE_COPY_DST or GpuTexture.USAGE_TEXTURE_BINDING, source.format, source.getWidth(0), source.getHeight(0), 1, 1)
        copy = fresh
        return device.createTextureView(fresh).also { copyView = it }
    }

    private fun draw() {
        val current = batch ?: return
        if (WinterPost.quality == WinterPost.Quality.OFF) return
        val client = Minecraft.getInstance()
        if (client.level == null) return
        val target = client.gameRenderer.mainRenderTarget()
        val source = target.colorTexture ?: return
        val colour = target.colorTextureView ?: return
        val depth = target.depthTextureView ?: return

        val camera = client.gameRenderer.mainCamera().position()
        val partial = client.deltaTracker.getGameTimeDeltaPartialTick(false)
        val stars = client.gameRenderer.mainCamera().attributeProbe().getValue(EnvironmentAttributes.STAR_BRIGHTNESS, partial) as Float
        val night = (stars * 2.2f).coerceIn(0f, 1f)

        val view = copyOf(source)
        val encoder = RenderSystem.getDevice().createCommandEncoder()
        encoder.copyTextureToTexture(source, copy!!, 0, 0, 0, 0, 0, source.getWidth(0), source.getHeight(0))

        val offset = Vector3f((current.originX - camera.x).toFloat(), (current.originY - camera.y).toFloat(), (current.originZ - camera.z).toFloat())
        val values = Matrix4f().zero()
            .m00(if (RenderSystem.getDevice().deviceInfo.isZZeroToOne) 1f else 0f)
            .m01(night)
            .m20(camera.x.toFloat()).m22(camera.z.toFloat())
        val transform = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), Vector4f(1f, 1f, 1f, 1f), offset, values)
        val indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS)
        encoder.createRenderPass({ "sniffa ice mirror" }, colour, Optional.empty()).use { pass ->
            pass.setPipeline(PIPELINE)
            RenderSystem.bindDefaultUniforms(pass)
            pass.setUniform("DynamicTransforms", transform)
            pass.bindTexture("SceneSampler", view, sampler())
            pass.bindTexture("DepthSampler", depth, nearest())
            pass.setIndexBuffer(indices.getBuffer(current.quads * 6), indices.type())
            pass.setVertexBuffer(0, current.vertices.slice())
            pass.drawIndexed(current.quads * 6, 1, 0, 0, 0)
        }
    }
}
