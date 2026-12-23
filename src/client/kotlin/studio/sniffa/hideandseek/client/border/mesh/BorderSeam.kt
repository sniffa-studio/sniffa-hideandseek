package studio.sniffa.hideandseek.client.border.mesh

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.core.BlockPos
import net.minecraft.world.phys.Vec3
import org.joml.Matrix4f
import studio.sniffa.hideandseek.client.border.BorderZone
import studio.sniffa.hideandseek.client.border.seam.SeamArc
import studio.sniffa.hideandseek.client.border.seam.SeamGeometry
import studio.sniffa.hideandseek.client.border.seam.SeamGround
import studio.sniffa.hideandseek.client.border.seam.SeamQuads
import java.lang.ref.WeakReference
import kotlin.math.abs
import kotlin.math.hypot

class BorderSeam(rise: Float = 0f) {

    class Mesh(val vertices: GpuBuffer, val indexCount: Int, val reach: Double)

    private companion object {
        const val REBUILD_MILLIS = 1000L
        const val MOVE_BLOCKS = 6.0
        const val RADIUS_BLOCKS = 0.5
        const val REACH_BLOCKS = 96.0
        const val HEIGHTS_MILLIS = 8000L
        const val UNKNOWN = Int.MIN_VALUE
    }

    private val geometry = SeamGeometry(rise)

    private var mesh: Mesh? = null
    private var builtFor: BorderZone.Ring? = null
    private var builtFrom: Vec3 = Vec3.ZERO
    private var builtAt = 0L
    private val heights = Long2IntOpenHashMap().apply { defaultReturnValue(UNKNOWN) }
    private var heightsOf = WeakReference<ClientLevel>(null)
    private var heightsSince = 0L

    fun meshFor(ring: BorderZone.Ring, camera: Vec3): Mesh? {
        val now = System.currentTimeMillis()
        val built = builtFor

        val stale = built == null ||
            built.centerX != ring.centerX ||
            built.centerZ != ring.centerZ ||
            abs(built.radius - ring.radius) >= RADIUS_BLOCKS ||
            hypot(camera.x - builtFrom.x, camera.z - builtFrom.z) >= MOVE_BLOCKS ||
            now - builtAt >= REBUILD_MILLIS

        if (stale) {
            drop()
            mesh = build(ring, camera)
            builtFor = ring
            builtFrom = camera
            builtAt = now
        }

        return mesh
    }

    fun scaleFor(ring: BorderZone.Ring): Double {
        val built = builtFor ?: return 1.0
        if (built.radius <= 0.0) return 1.0
        return ring.radius / built.radius
    }

    fun drop() {
        mesh?.vertices?.close()
        mesh = null
        builtFor = null
    }

    fun uniforms(reach: Double, motion: BorderZone.Motion): Matrix4f {
        val values = FloatArray(16)
        values[3] = when (motion) {
            BorderZone.Motion.SHRINKING -> -1f
            BorderZone.Motion.GROWING -> 1f
            BorderZone.Motion.STATIONARY -> 0f
        }
        values[12] = reach.toFloat()
        return Matrix4f().set(values)
    }

    private fun ground(level: ClientLevel, x: Int, z: Int, pos: BlockPos.MutableBlockPos): Int? {
        val key = BlockPos.asLong(x, 0, z)
        val known = heights.get(key)
        if (known != UNKNOWN) return known
        return SeamGround.at(level, x, z, pos)?.also { heights.put(key, it) }
    }

    private fun build(ring: BorderZone.Ring, camera: Vec3): Mesh? {
        val client = Minecraft.getInstance()
        val level = client.level ?: return null

        val reach = minOf(client.options.renderDistance().get() * 16.0, REACH_BLOCKS)
        val arc = SeamArc.visible(ring, camera, reach) ?: return null
        val pos = BlockPos.MutableBlockPos()
        val now = System.currentTimeMillis()
        if (level !== heightsOf.get() || now - heightsSince > HEIGHTS_MILLIS) {
            heights.clear()
            heightsOf = WeakReference(level)
            heightsSince = now
        }
        val groundAt = { bx: Int, bz: Int -> ground(level, bx, bz, pos) }

        val quads = SeamQuads()
        geometry.wall(ring, arc, groundAt, quads)
        geometry.strip(ring, arc, groundAt, quads)
        if (quads.count == 0) return null

        val format = DefaultVertexFormat.POSITION_TEX
        ByteBufferBuilder(format.vertexSize * 4 * quads.count).use { storage ->
            val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)
            val floats = quads.floats
            var i = 0
            while (i < quads.size) {
                builder.addVertex(floats[i], floats[i + 1], floats[i + 2]).setUv(floats[i + 3], floats[i + 4])
                i += SeamQuads.FLOATS_PER_VERTEX
            }
            builder.buildOrThrow().use {
                val buffer = RenderSystem.getDevice().createBuffer(
                    { "sniffa border seam" },
                    GpuBuffer.USAGE_VERTEX,
                    it.vertexBuffer(),
                )
                return Mesh(buffer, quads.count * 6, reach)
            }
        }
    }
}
