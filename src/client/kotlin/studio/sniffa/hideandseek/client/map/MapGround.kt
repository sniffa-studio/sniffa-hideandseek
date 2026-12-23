package studio.sniffa.hideandseek.client.map

import studio.sniffa.hideandseek.client.map.paint.BlockRelief
import studio.sniffa.hideandseek.net.payload.map.MapMetaPayload
import kotlin.math.floor

class MapGround(private val meta: MapMetaPayload, private val scene: ByteArray) {

    val size = meta.size

    private val columns = size * size

    val rises = levels(0, columns)
    private val seen = levels(columns, columns * 2)

    fun blockAt(cell: Int): Int = word(cell) and FRONT - 1

    fun frontAt(cell: Int): Boolean = word(cell) and FRONT != 0

    fun riseAt(cell: Int): Int = seen[cell]

    fun rowAt(cell: Int): Int {
        val reach = cell / size + seen[cell]
        return Math.floorDiv(reach, 2) - if (frontAt(cell)) 1 else 0
    }

    fun lift(worldX: Double, worldZ: Double): Double =
        index(worldX.toBlock() - meta.originX, worldZ.toBlock() - meta.originZ)?.let { rises[it] * BlockRelief.LIFT } ?: 0.0

    fun levelAround(worldX: Double, worldZ: Double): Double {
        val x = worldX.toBlock() - meta.originX
        val z = worldZ.toBlock() - meta.originZ
        val near = ArrayList<Int>()
        for (dz in -AROUND..AROUND step 2) for (dx in -AROUND..AROUND step 2) index(x + dx, z + dz)?.let { near += rises[it] }
        return (near.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: 0) * BlockRelief.LIFT
    }

    fun shownAt(worldX: Double, mapZ: Double): Double {
        val x = worldX.toBlock() - meta.originX
        val line = floor((mapZ - meta.originZ) * 2).toInt()
        if (x !in 0 until size || line !in 0 until size * 2) return mapZ
        val cell = line * size + x
        return if (blockAt(cell) == NOTHING) mapZ else meta.originZ + rowAt(cell) + 0.5
    }

    private fun word(cell: Int): Int =
        (scene[columns * 3 + cell].toInt() and 0xFF) or (scene[columns * 5 + cell].toInt() and 0xFF shl 8)

    private fun levels(from: Int, count: Int): IntArray {
        val levels = IntArray(count)
        var level = GROUND_LEVEL
        for (at in 0 until count) {
            if (at % size == 0) level = GROUND_LEVEL
            level = level + scene[from + at] and 0xFF
            levels[at] = level - GROUND_LEVEL
        }
        return levels
    }

    private fun index(x: Int, z: Int): Int? = if (x in 0 until size && z in 0 until size) z * size + x else null

    private fun Double.toBlock(): Int = floor(this).toInt()

    companion object {
        const val NOTHING = 255
        const val BYTES_PER_COLUMN = 7

        private const val FRONT = 1 shl 14
        private const val GROUND_LEVEL = 64
        private const val AROUND = 40
    }
}
