package studio.sniffa.hideandseek.client.cinema.stage

import it.unimi.dsi.fastutil.ints.IntArrayList
import net.minecraft.client.Minecraft
import net.minecraft.core.particles.DustParticleOptions
import net.minecraft.world.item.component.FireworkExplosion
import net.minecraft.world.phys.Vec3
import java.util.Random
import kotlin.math.cos
import kotlin.math.sin

object StageFireworks {

    private const val CONFETTI = 70
    private val CONFETTI_COLOURS = intArrayOf(0xE8394A, 0x3FBF6E, 0xF2C65A, 0xFFFFFF)
    private val FIREWORK_COLOURS = intArrayOf(0xF2C65A, 0xE8394A, 0x3FBF6E, 0xFFFFFF, 0x9FD3FF)
    private val FIREWORK_SHAPES = arrayOf(FireworkExplosion.Shape.LARGE_BALL, FireworkExplosion.Shape.STAR, FireworkExplosion.Shape.BURST, FireworkExplosion.Shape.SMALL_BALL)
    private const val FINALE_BURSTS = 9
    private const val FINALE_EVERY_MILLIS = 300L

    fun planFinale(show: StageShow, around: Vec3, from: Long) {
        plan(show, around, from, FINALE_BURSTS, FINALE_EVERY_MILLIS, 5.0, 8.0, 1.5, 6.0, 4.5, 7.5)
    }

    private fun plan(
        show: StageShow, around: Vec3, from: Long, count: Int, every: Long,
        nearBack: Double, farBack: Double, nearSide: Double, farSide: Double, low: Double, high: Double,
    ) {
        val random = Random(from)
        repeat(count) { index ->
            val back = nearBack + random.nextDouble() * (farBack - nearBack)
            val across = (if (index % 2 == 0) 1 else -1) * (nearSide + random.nextDouble() * (farSide - nearSide))
            val up = low + random.nextDouble() * (high - low)
            val at = around.subtract(show.facing.scale(back)).add(show.side.scale(across)).add(0.0, up, 0.0)
            val first = FIREWORK_COLOURS[random.nextInt(FIREWORK_COLOURS.size)]
            val second = FIREWORK_COLOURS[random.nextInt(FIREWORK_COLOURS.size)]
            val explosion = FireworkExplosion(
                FIREWORK_SHAPES[index % FIREWORK_SHAPES.size],
                IntArrayList.of(first, second),
                IntArrayList.of(0xFFFFFF),
                true,
                index % 2 == 0,
            )
            show.fireworks += FireworkBurst(from + index * every, at.x, at.y, at.z, explosion)
        }
    }

    fun fire(show: StageShow, now: Long) {
        val level = Minecraft.getInstance().level ?: return
        for (burst in show.fireworks) {
            if (burst.fired || now < burst.at) continue
            burst.fired = true
            level.createFireworks(burst.x, burst.y, burst.z, 0.0, 0.0, 0.0, listOf(burst.explosion))
        }
    }

    fun confetti(spot: Vec3) {
        val level = Minecraft.getInstance().level ?: return
        val random = level.random
        repeat(CONFETTI) {
            val colour = CONFETTI_COLOURS[random.nextInt(CONFETTI_COLOURS.size)]
            val angle = random.nextDouble() * Math.PI * 2
            val speed = 0.12 + random.nextDouble() * 0.22
            level.addParticle(
                DustParticleOptions(colour, 1.1f + random.nextFloat() * 0.6f),
                spot.x, spot.y + 0.9, spot.z,
                cos(angle) * speed, 0.25 + random.nextDouble() * 0.3, sin(angle) * speed,
            )
        }
    }
}
