package studio.sniffa.hideandseek.client.cinema.veil

import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import net.minecraft.world.level.chunk.status.ChunkStatus
import net.minecraft.world.phys.Vec3

object WorldReady {

    private const val CHUNKS_AROUND = 3
    private const val LEAST_BUILD_MILLIS = 200L
    private const val LONGEST_QUEUE_MILLIS = 4_000L
    private const val CALM_FRAMES = 6

    private var calm = 0

    fun arrived(centre: Vec3): Boolean {
        val level = Minecraft.getInstance().level ?: return false
        val at = BlockPos.containing(centre)
        val x = at.x shr 4
        val z = at.z shr 4
        for (dx in -CHUNKS_AROUND..CHUNKS_AROUND) {
            for (dz in -CHUNKS_AROUND..CHUNKS_AROUND) {
                level.chunkSource.getChunk(x + dx, z + dz, ChunkStatus.FULL, false) ?: return false
            }
        }
        return true
    }

    fun built(centre: Vec3, sinceMillis: Long): Boolean {
        val renderer = Minecraft.getInstance().levelRenderer
        val done = renderer.isSectionCompiledAndVisible(BlockPos.containing(centre)) && renderer.hasRenderedAllSections()
        calm = if (done) calm + 1 else 0
        if (sinceMillis < LEAST_BUILD_MILLIS) return false
        return calm >= CALM_FRAMES || sinceMillis > LONGEST_QUEUE_MILLIS
    }

    fun redraw() {
        calm = 0
        val client = Minecraft.getInstance()
        val level = client.level ?: return
        runCatching {
            client.levelRenderer.invalidateCompiledGeometry(level, client.options, client.gameRenderer.mainCamera(), client.blockColors)
        }
    }
}
