package studio.sniffa.hideandseek.client.border.seam

import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.tags.BlockTags
import net.minecraft.world.level.levelgen.Heightmap

object SeamGround {

    private const val LEAF_DEPTH = 96

    fun at(level: ClientLevel, x: Int, z: Int, pos: BlockPos.MutableBlockPos): Int? {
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
