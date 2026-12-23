package studio.sniffa.hideandseek.client.seeker.radar

import net.minecraft.world.entity.Entity

object GlowSight {

    @Volatile
    private var lit: Set<Int> = emptySet()

    @Volatile
    private var until = 0L

    @Volatile
    var blinking = false
        private set

    fun accept(entityIds: List<Int>, seconds: Int) {
        lit = entityIds.toSet()
        blinking = seconds < 0
        until = System.currentTimeMillis() + kotlin.math.abs(seconds) * 1000L
    }

    fun forget() {
        lit = emptySet()
        until = 0L
        blinking = false
    }

    fun active(): Boolean = until != 0L && System.currentTimeMillis() < until

    fun glowing(entity: Entity): Boolean = entity.id in lit
}
