package studio.sniffa.hideandseek.client.winter.deco

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.pipeline.BindGroupLayout
import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.systems.RenderSystem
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
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.world.attribute.EnvironmentAttributes
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.Vec3
import org.joml.Matrix4f
import org.joml.Vector4f
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.net.Handshake
import studio.sniffa.hideandseek.client.setup.Switches
import studio.sniffa.hideandseek.client.render.CameraSpace
import studio.sniffa.hideandseek.client.render.QuadPass
import studio.sniffa.hideandseek.client.render.Samplers
import studio.sniffa.hideandseek.client.render.SceneCopy
import studio.sniffa.hideandseek.client.winter.post.WinterPost

object IceMirror {

    private const val REACH = 96
    private const val SCAN_EVERY_TICKS = 20
    private const val RESCAN_MOVE = 6.0
    private const val REFRESH_EVERY_TICKS = 100
    private const val DEPTH = 48
    private const val LIFT = 0.002f

    private val PIPELINE: RenderPipeline = RenderPipeline.builder()
        .withLocation(HideAndSeek.id("pipeline/ice_mirror"))
        .withVertexShader(HideAndSeek.id("core/icemirror"))
        .withFragmentShader(HideAndSeek.id("core/icemirror"))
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
    private var scannedAt: Vec3? = null

    private val scene = SceneCopy("sniffa ice scene")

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

    private val MIRROR_ICE = Identifier.withDefaultNamespace("waxed_oxidized_copper")

    private val mirrorBlock by lazy { BuiltInRegistries.BLOCK.getOptional(MIRROR_ICE).orElse(null) }

    private fun isIce(state: BlockState): Boolean = state.block === mirrorBlock

    private fun tick(client: Minecraft) {
        val level = client.level
        if (level == null || !Handshake.onEventServer || WinterPost.quality == WinterPost.Quality.OFF) {
            forget()
            return
        }
        if (++ticks % SCAN_EVERY_TICKS != 0) return
        val camera = client.gameRenderer.mainCamera().position()
        val last = scannedAt
        if (last != null && last.distanceTo(camera) < RESCAN_MOVE && ticks % REFRESH_EVERY_TICKS != 0) return
        scannedAt = camera
        batch?.close()
        batch = build(level, BlockPos.containing(camera.x, camera.y, camera.z))
    }

    private fun build(level: ClientLevel, origin: BlockPos): Batch? {
        val tops = ArrayList<BlockPos>()
        val pos = BlockPos.MutableBlockPos()
        val above = BlockPos.MutableBlockPos()
        for (cx in ((origin.x - REACH) shr 4)..((origin.x + REACH) shr 4)) for (cz in ((origin.z - REACH) shr 4)..((origin.z + REACH) shr 4)) {
            if (!level.hasChunk(cx, cz)) continue
            val chunk = level.getChunk(cx, cz)
            val sections = chunk.sections
            for (index in sections.indices) {
                val section = sections[index]
                if (section.hasOnlyAir() || !section.maybeHas { isIce(it) }) continue
                val baseY = chunk.getSectionYFromSectionIndex(index) shl 4
                if (baseY + 15 < origin.y - DEPTH || baseY > origin.y + DEPTH) continue
                for (ly in 0..15) for (lz in 0..15) for (lx in 0..15) {
                    if (!isIce(section.getBlockState(lx, ly, lz))) continue
                    val x = (cx shl 4) + lx
                    val z = (cz shl 4) + lz
                    val dx = x - origin.x
                    val dz = z - origin.z
                    if (dx * dx + dz * dz > REACH * REACH) continue
                    pos.set(x, baseY + ly, z)
                    above.set(x, baseY + ly + 1, z)
                    if (level.getBlockState(above).isSolidRender) continue
                    tops.add(pos.immutable())
                }
            }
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

    private fun draw() {
        val current = batch ?: return
        if (!Handshake.onEventServer) return
        if (WinterPost.quality == WinterPost.Quality.OFF || !Switches.on(Switches.ICE_MIRROR)) return
        val client = Minecraft.getInstance()
        if (client.level == null) return
        val target = client.gameRenderer.mainRenderTarget()
        val source = target.colorTexture ?: return
        val colour = target.colorTextureView ?: return
        val depth = target.depthTextureView ?: return

        val camera = client.gameRenderer.mainCamera().position()
        val partial = client.deltaTracker.getGameTimeDeltaPartialTick(false)
        val stars = client.gameRenderer.mainCamera().attributeProbe().getValue(EnvironmentAttributes.STAR_BRIGHTNESS, partial)
        val night = (stars * 2.2f).coerceIn(0f, 1f)

        val encoder = RenderSystem.getDevice().createCommandEncoder()
        val view = scene.of(source, encoder)

        val offset = CameraSpace.offset(current.originX.toDouble(), current.originY.toDouble(), current.originZ.toDouble(), camera)
        val values = Matrix4f().zero()
            .m00(if (RenderSystem.getDevice().deviceInfo.isZZeroToOne) 1f else 0f)
            .m01(night)
            .m20(camera.x.toFloat()).m22(camera.z.toFloat())
        val transform = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), Vector4f(1f, 1f, 1f, 1f), offset, values)
        QuadPass.draw(
            "sniffa ice mirror",
            PIPELINE,
            colour,
            null,
            transform,
            current.vertices.slice(),
            current.quads * 6,
            encoder = encoder,
            bind = { pass ->
                pass.bindTexture("SceneSampler", view, Samplers.linear)
                pass.bindTexture("DepthSampler", depth, Samplers.nearest)
            },
        )
    }
}
