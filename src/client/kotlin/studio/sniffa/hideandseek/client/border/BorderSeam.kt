package studio.sniffa.hideandseek.client.border

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.tags.BlockTags
import net.minecraft.world.level.levelgen.Heightmap
import net.minecraft.world.phys.Vec3
import org.joml.Matrix4f
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

class BorderSeam(private val rise: Float = 0f) {

    class Mesh(val vertices: GpuBuffer, val indexCount: Int, val reach: Double)

    private companion object {
        const val WALL_STEP_BLOCKS = 0.25
        const val COLUMN_SCAN_BLOCKS = 0.5
        const val COLUMN_SLACK = 0.75
        const val HEIGHT_BLOCKS = 1.6
        const val HALF_WIDTH = 1.2
        const val LIFT = 0.02f
        const val ACROSS = 2f

        const val REBUILD_MILLIS = 1000L
        const val MOVE_BLOCKS = 6.0
        const val RADIUS_BLOCKS = 0.5
        const val LEAF_DEPTH = 96
        const val FLOATS_PER_VERTEX = 5
        const val RISER_LIMIT = 2
        const val REACH_BLOCKS = 96.0
    }

    private var mesh: Mesh? = null
    private var builtFor: BorderZone.Ring? = null
    private var builtFrom: Vec3 = Vec3.ZERO
    private var builtAt = 0L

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

    private class Arc(val from: Double, val to: Double, val facing: Double)

    private class Quads {
        val floats = ArrayList<Float>()

        fun vertex(x: Double, y: Double, z: Double, u: Double, v: Double) {
            floats += x.toFloat()
            floats += y.toFloat()
            floats += z.toFloat()
            floats += u.toFloat()
            floats += v.toFloat()
        }

        val count: Int get() = floats.size / FLOATS_PER_VERTEX / 4
    }

    private fun build(ring: BorderZone.Ring, camera: Vec3): Mesh? {
        val client = Minecraft.getInstance()
        val level = client.level ?: return null

        val reach = minOf(client.options.renderDistance().get() * 16.0, REACH_BLOCKS)
        val arc = arc(ring, camera, reach) ?: return null
        val pos = BlockPos.MutableBlockPos()
        val heights = HashMap<Long, Int?>()
        val groundAt = { bx: Int, bz: Int -> heights.getOrPut(BlockPos.asLong(bx, 0, bz)) { ground(level, bx, bz, pos) } }

        val quads = Quads()
        wall(ring, arc, groundAt, quads)
        strip(ring, arc, groundAt, quads)
        if (quads.count == 0) return null

        val format = DefaultVertexFormat.POSITION_TEX
        ByteBufferBuilder(format.vertexSize * 4 * quads.count).use { storage ->
            val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)
            val floats = quads.floats
            var i = 0
            while (i < floats.size) {
                builder.addVertex(floats[i], floats[i + 1], floats[i + 2]).setUv(floats[i + 3], floats[i + 4])
                i += FLOATS_PER_VERTEX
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

    private fun arc(ring: BorderZone.Ring, camera: Vec3, reach: Double): Arc? {
        val radius = ring.radius
        if (radius <= 0.0) return null
        val dx = camera.x - ring.centerX
        val dz = camera.z - ring.centerZ
        val away = hypot(dx, dz)
        val facing = atan2(dz, dx)
        val spread = if (away < 1.0e-6) {
            Math.PI
        } else {
            val cosine = (radius * radius + away * away - reach * reach) / (2.0 * radius * away)
            if (cosine > 1.0) return null
            acos(cosine.coerceAtLeast(-1.0))
        }
        return Arc(facing - spread, facing + spread, facing)
    }

    private fun wall(ring: BorderZone.Ring, arc: Arc, groundAt: (Int, Int) -> Int?, quads: Quads) {
        val radius = ring.radius
        val step = WALL_STEP_BLOCKS / radius
        val first = floor(arc.from / step).toLong()
        val last = ceil(arc.to / step).toLong()
        for (index in first until last) {
            val a0 = index * step
            val a1 = a0 + step
            val middle = (a0 + a1) / 2.0
            val ground = groundAt(
                floor(ring.centerX + cos(middle) * radius).toInt(),
                floor(ring.centerZ + sin(middle) * radius).toInt(),
            ) ?: continue
            val bottom = ground.toDouble()
            val top = bottom + HEIGHT_BLOCKS
            val x0 = cos(a0) * radius
            val z0 = sin(a0) * radius
            val x1 = cos(a1) * radius
            val z1 = sin(a1) * radius
            quads.vertex(x0, bottom, z0, a0 * radius, rise.toDouble())
            quads.vertex(x1, bottom, z1, a1 * radius, rise.toDouble())
            quads.vertex(x1, top, z1, a1 * radius, (rise + ACROSS).toDouble())
            quads.vertex(x0, top, z0, a0 * radius, (rise + ACROSS).toDouble())
        }
    }

    private fun strip(ring: BorderZone.Ring, arc: Arc, groundAt: (Int, Int) -> Int?, quads: Quads) {
        val radius = ring.radius
        val band = HALF_WIDTH + COLUMN_SLACK
        val columns = LinkedHashSet<Long>()
        val step = COLUMN_SCAN_BLOCKS / radius
        var angle = arc.from
        while (angle <= arc.to) {
            var across = -band - 1.0
            while (across <= band + 1.0) {
                val x = ring.centerX + cos(angle) * (radius + across)
                val z = ring.centerZ + sin(angle) * (radius + across)
                columns += BlockPos.asLong(floor(x).toInt(), 0, floor(z).toInt())
                across += COLUMN_SCAN_BLOCKS
            }
            angle += step
        }

        for (column in columns) {
            val bx = BlockPos.getX(column)
            val bz = BlockPos.getZ(column)
            val centre = hypot(bx + 0.5 - ring.centerX, bz + 0.5 - ring.centerZ)
            if (abs(centre - radius) > band) continue
            val ground = groundAt(bx, bz) ?: continue
            val y = ground + LIFT.toDouble()
            corner(ring, arc, bx.toDouble(), y, bz.toDouble(), quads)
            corner(ring, arc, bx + 1.0, y, bz.toDouble(), quads)
            corner(ring, arc, bx + 1.0, y, bz + 1.0, quads)
            corner(ring, arc, bx.toDouble(), y, bz + 1.0, quads)

            riser(ring, arc, ground, groundAt(bx + 1, bz), bx + 1.0 - LIFT, bz.toDouble(), bx + 1.0 - LIFT, bz + 1.0, quads)
            riser(ring, arc, ground, groundAt(bx - 1, bz), bx + LIFT.toDouble(), bz.toDouble(), bx + LIFT.toDouble(), bz + 1.0, quads)
            riser(ring, arc, ground, groundAt(bx, bz + 1), bx.toDouble(), bz + 1.0 - LIFT, bx + 1.0, bz + 1.0 - LIFT, quads)
            riser(ring, arc, ground, groundAt(bx, bz - 1), bx.toDouble(), bz + LIFT.toDouble(), bx + 1.0, bz + LIFT.toDouble(), quads)
        }
    }

    private fun riser(
        ring: BorderZone.Ring, arc: Arc, ground: Int, neighbour: Int?,
        x0: Double, z0: Double, x1: Double, z1: Double, quads: Quads,
    ) {
        if (neighbour == null || neighbour <= ground || neighbour - ground > RISER_LIMIT) return
        val bottom = ground + LIFT.toDouble()
        val top = neighbour + LIFT.toDouble()
        corner(ring, arc, x0, bottom, z0, quads)
        corner(ring, arc, x1, bottom, z1, quads)
        corner(ring, arc, x1, top, z1, quads)
        corner(ring, arc, x0, top, z0, quads)
    }

    private fun corner(ring: BorderZone.Ring, arc: Arc, worldX: Double, y: Double, worldZ: Double, quads: Quads) {
        val x = worldX - ring.centerX
        val z = worldZ - ring.centerZ
        var angle = atan2(z, x)
        angle += Math.PI * 2.0 * Math.round((arc.facing - angle) / (Math.PI * 2.0))
        val across = ((hypot(x, z) - ring.radius) / HALF_WIDTH * ACROSS).coerceIn(-ACROSS.toDouble(), ACROSS.toDouble())
        quads.vertex(x, y, z, angle * ring.radius, across)
    }

    private fun ground(level: ClientLevel, x: Int, z: Int, pos: BlockPos.MutableBlockPos): Int? {
        if (!level.hasChunk(x shr 4, z shr 4)) return null

        var y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z)
        if (y <= level.minY) return null

        var depth = 0
        while (y > level.minY && depth < LEAF_DEPTH) {
            val below = level.getBlockState(pos.set(x, y - 1, z))
            if (!below.isAir && !below.`is`(BlockTags.LEAVES) && below.isFaceSturdy(level, pos, Direction.UP)) break
            y--
            depth++
        }

        return y
    }
}
