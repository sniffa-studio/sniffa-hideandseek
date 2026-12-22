package studio.sniffa.hideandseek.client.border.seam

import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet
import net.minecraft.core.BlockPos
import studio.sniffa.hideandseek.client.border.BorderZone
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

class SeamGeometry(private val rise: Float) {

    private companion object {
        const val WALL_STEP_BLOCKS = 0.25
        const val COLUMN_SCAN_BLOCKS = 0.5
        const val COLUMN_SLACK = 0.75
        const val HEIGHT_BLOCKS = 1.6
        const val HALF_WIDTH = 1.2
        const val LIFT = 0.02f
        const val ACROSS = 2f
        const val RISER_LIMIT = 2
    }

    fun wall(ring: BorderZone.Ring, arc: SeamArc, groundAt: (Int, Int) -> Int?, quads: SeamQuads) {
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

    fun strip(ring: BorderZone.Ring, arc: SeamArc, groundAt: (Int, Int) -> Int?, quads: SeamQuads) {
        val radius = ring.radius
        val band = HALF_WIDTH + COLUMN_SLACK
        val columns = LongLinkedOpenHashSet()
        val step = COLUMN_SCAN_BLOCKS / radius
        var angle = arc.from
        while (angle <= arc.to) {
            var across = -band - 1.0
            while (across <= band + 1.0) {
                val x = ring.centerX + cos(angle) * (radius + across)
                val z = ring.centerZ + sin(angle) * (radius + across)
                columns.add(BlockPos.asLong(floor(x).toInt(), 0, floor(z).toInt()))
                across += COLUMN_SCAN_BLOCKS
            }
            angle += step
        }

        val each = columns.iterator()
        while (each.hasNext()) {
            val column = each.nextLong()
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
        ring: BorderZone.Ring, arc: SeamArc, ground: Int, neighbour: Int?,
        x0: Double, z0: Double, x1: Double, z1: Double, quads: SeamQuads,
    ) {
        if (neighbour == null || neighbour <= ground || neighbour - ground > RISER_LIMIT) return
        val bottom = ground + LIFT.toDouble()
        val top = neighbour + LIFT.toDouble()
        corner(ring, arc, x0, bottom, z0, quads)
        corner(ring, arc, x1, bottom, z1, quads)
        corner(ring, arc, x1, top, z1, quads)
        corner(ring, arc, x0, top, z0, quads)
    }

    private fun corner(ring: BorderZone.Ring, arc: SeamArc, worldX: Double, y: Double, worldZ: Double, quads: SeamQuads) {
        val x = worldX - ring.centerX
        val z = worldZ - ring.centerZ
        var angle = atan2(z, x)
        angle += Math.PI * 2.0 * Math.round((arc.facing - angle) / (Math.PI * 2.0))
        val across = ((hypot(x, z) - ring.radius) / HALF_WIDTH * ACROSS).coerceIn(-ACROSS.toDouble(), ACROSS.toDouble())
        quads.vertex(x, y, z, angle * ring.radius, across)
    }
}
