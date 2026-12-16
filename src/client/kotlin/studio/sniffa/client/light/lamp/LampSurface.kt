package studio.sniffa.client.light.lamp

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.RenderShape
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3
import net.minecraft.world.phys.shapes.CollisionContext

class LampSurface(val x: Double, val y: Double, val z: Double, val vertices: GpuBuffer, val indexCount: Int) : AutoCloseable {

    override fun close() {
        vertices.close()
    }

    companion object {

        private const val LIFT = 0.004
        private const val NUDGE = 0.04
        private const val MOST_FACES = 16_000

        private class Face(val box: AABB, val side: Direction)

        fun build(level: Level, lamp: Vec3, range: Double): LampSurface? {
            val centre = BlockPos.containing(lamp)
            val reach = range.toInt() + 1
            val limit = (range + 1.0) * (range + 1.0)
            val faces = ArrayList<Face>()
            val pos = BlockPos.MutableBlockPos()
            val next = BlockPos.MutableBlockPos()
            outer@ for (dx in -reach..reach) for (dy in -reach..reach) for (dz in -reach..reach) {
                if (dx * dx + dy * dy + dz * dz > limit) continue
                pos.set(centre.x + dx, centre.y + dy, centre.z + dz)
                val state = level.getBlockState(pos)
                if (state.isAir || state.renderShape == RenderShape.INVISIBLE) continue
                val shape = state.getShape(level, pos)
                if (shape.isEmpty) continue
                for (side in Direction.entries) {
                    next.setWithOffset(pos, side)
                    if (level.getBlockState(next).isSolidRender) continue
                    for (part in shape.toAabbs()) {
                        val box = part.move(pos.x.toDouble(), pos.y.toDouble(), pos.z.toDouble())
                        if (!facesLamp(box, side, lamp)) continue
                        faces += Face(box, side)
                        if (faces.size >= MOST_FACES) break@outer
                    }
                }
            }
            if (faces.isEmpty()) return null

            val seen = HashMap<Long, Float>()
            val format = DefaultVertexFormat.POSITION_COLOR
            ByteBufferBuilder(format.vertexSize * 4 * faces.size).use { storage ->
                val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)
                for (face in faces) {
                    val r = face.side.stepX * 0.5f + 0.5f
                    val g = face.side.stepY * 0.5f + 0.5f
                    val b = face.side.stepZ * 0.5f + 0.5f
                    corners(face.box, face.side) { cx, cy, cz ->
                        val key = key(cx, cy, cz, face.side)
                        val visible = seen.getOrPut(key) { visible(level, lamp, cx, cy, cz, face.side) }
                        builder.addVertex(
                            (cx - lamp.x + face.side.stepX * LIFT).toFloat(),
                            (cy - lamp.y + face.side.stepY * LIFT).toFloat(),
                            (cz - lamp.z + face.side.stepZ * LIFT).toFloat(),
                        ).setColor(r, g, b, visible)
                    }
                }
                builder.buildOrThrow().use { mesh ->
                    val buffer = RenderSystem.getDevice().createBuffer({ "sniffa lantern" }, GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer())
                    return LampSurface(lamp.x, lamp.y, lamp.z, buffer, faces.size * 6)
                }
            }
        }

        private fun facesLamp(box: AABB, side: Direction, lamp: Vec3): Boolean {
            val plane = when (side) {
                Direction.UP -> box.maxY
                Direction.DOWN -> box.minY
                Direction.EAST -> box.maxX
                Direction.WEST -> box.minX
                Direction.SOUTH -> box.maxZ
                Direction.NORTH -> box.minZ
            }
            val along = when (side.axis) {
                Direction.Axis.X -> lamp.x
                Direction.Axis.Y -> lamp.y
                Direction.Axis.Z -> lamp.z
            }
            return (along - plane) * side.axisDirection.step > 0.0
        }

        private fun visible(level: Level, lamp: Vec3, x: Double, y: Double, z: Double, side: Direction): Float {
            val dx = lamp.x - x
            val dy = lamp.y - y
            val dz = lamp.z - z
            val length = Math.sqrt(dx * dx + dy * dy + dz * dz)
            if (length < 1.0e-3) return 1f
            val target = Vec3(
                x + side.stepX * NUDGE + dx / length * NUDGE,
                y + side.stepY * NUDGE + dy / length * NUDGE,
                z + side.stepZ * NUDGE + dz / length * NUDGE,
            )
            val hit = level.clip(ClipContext(lamp, target, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty()))
            return if (hit.type == HitResult.Type.MISS) 1f else 0f
        }

        private fun key(x: Double, y: Double, z: Double, side: Direction): Long {
            val qx = Math.round(x * 16.0) and 0xFFFFF
            val qy = Math.round(y * 16.0) and 0x3FFF
            val qz = Math.round(z * 16.0) and 0xFFFFF
            return (qx shl 40) or (qy shl 26) or (qz shl 6) or side.ordinal.toLong()
        }

        private inline fun corners(box: AABB, side: Direction, action: (Double, Double, Double) -> Unit) {
            when (side) {
                Direction.UP -> { val y = box.maxY; action(box.minX, y, box.minZ); action(box.minX, y, box.maxZ); action(box.maxX, y, box.maxZ); action(box.maxX, y, box.minZ) }
                Direction.DOWN -> { val y = box.minY; action(box.minX, y, box.minZ); action(box.maxX, y, box.minZ); action(box.maxX, y, box.maxZ); action(box.minX, y, box.maxZ) }
                Direction.NORTH -> { val z = box.minZ; action(box.minX, box.minY, z); action(box.minX, box.maxY, z); action(box.maxX, box.maxY, z); action(box.maxX, box.minY, z) }
                Direction.SOUTH -> { val z = box.maxZ; action(box.minX, box.minY, z); action(box.maxX, box.minY, z); action(box.maxX, box.maxY, z); action(box.minX, box.maxY, z) }
                Direction.WEST -> { val x = box.minX; action(x, box.minY, box.minZ); action(x, box.minY, box.maxZ); action(x, box.maxY, box.maxZ); action(x, box.maxY, box.minZ) }
                Direction.EAST -> { val x = box.maxX; action(x, box.minY, box.minZ); action(x, box.maxY, box.minZ); action(x, box.maxY, box.maxZ); action(x, box.minY, box.maxZ) }
            }
        }
    }
}
