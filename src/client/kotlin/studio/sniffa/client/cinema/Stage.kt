package studio.sniffa.client.cinema

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.core.particles.DustParticleOptions
import net.minecraft.sounds.SoundEvents
import it.unimi.dsi.fastutil.ints.IntArrayList
import net.minecraft.world.item.component.FireworkExplosion
import net.minecraft.world.phys.Vec3
import org.joml.Vector3f
import org.joml.Vector4f
import studio.sniffa.client.light.beam.Beam
import studio.sniffa.client.light.beam.ShaftMesh
import studio.sniffa.client.light.beam.Spotlights
import studio.sniffa.client.light.lamp.Lanterns
import studio.sniffa.client.prop.Props
import studio.sniffa.prop.PropKind
import kotlin.math.cos
import kotlin.math.sin

object Stage {

    private const val DRUM_MILLIS = 1800L
    private const val DRUM_SLOWEST = 190L
    private const val DRUM_FASTEST = 45L
    private const val BURST_SECONDS = 0.5
    private const val LIGHT_ASIDE = 7.5
    private const val LIGHT_AHEAD = 6.0
    private const val LIGHT_UP = 8.0
    private const val WANDER_SIDE = 4.5
    private const val WANDER_DEPTH = 2.0
    private const val SHAFT_DEGREES = 7.0
    private const val CONE_OUTER_DEGREES = 11.0
    private const val CONE_INNER_DEGREES = 6.0
    private const val CONE_RANGE = 26f
    private const val CONE_REACH = 14f
    private const val CONE_LIFT = 0.8f
    private const val CONE_GLOW = 0.12f
    private const val SHAFT_GAIN = 0.22f
    private const val FADE_MILLIS = 700L
    private const val CONFETTI = 70
    private const val GIFT_ABOVE = 0.0

    private val PLACE_TINTS = arrayOf(
        Vector3f(1f, 0.86f, 0.52f),
        Vector3f(0.86f, 0.92f, 1f),
        Vector3f(1f, 0.74f, 0.5f),
    )
    private val SWEEP_TINT = Vector3f(1f, 0.93f, 0.8f)

    private val CONFETTI_COLOURS = intArrayOf(0xE8394A, 0x3FBF6E, 0xF2C65A, 0xFFFFFF)

    private val FIREWORK_COLOURS = intArrayOf(0xF2C65A, 0xE8394A, 0x3FBF6E, 0xFFFFFF, 0x9FD3FF)
    private val FIREWORK_SHAPES = arrayOf(FireworkExplosion.Shape.LARGE_BALL, FireworkExplosion.Shape.STAR, FireworkExplosion.Shape.BURST, FireworkExplosion.Shape.SMALL_BALL)
    private const val FINALE_BURSTS = 9
    private const val FINALE_EVERY_MILLIS = 300L

    private class Burst(val at: Long, val x: Double, val y: Double, val z: Double, val explosion: FireworkExplosion) {
        var fired = false
    }

    private class Spot(val side: Double, val phase: Double) {
        var shaft: ShaftMesh? = null
        var retired: ShaftMesh? = null

        fun close() {
            shaft?.close()
            shaft = null
            retired?.close()
            retired = null
        }
    }

    private class Show(
        val startedAt: Long,
        val length: Long,
        val spots: List<Vec3>,
        val reveals: LongArray,
        val centre: Vec3,
        val facing: Vec3,
        val side: Vec3,
        val tint: Vector3f?,
        val brightness: Float,
        val sweep: Boolean,
        val confetti: Boolean,
    ) {
        var drumAt = 0L
        val burst = BooleanArray(spots.size)
        val fireworks = ArrayList<Burst>()
    }

    @Volatile
    private var show: Show? = null

    private val lights = listOf(Spot(1.0, 0.0), Spot(-1.0, 1.9))

    fun install() {
        ClientTickEvents.END_CLIENT_TICK.register { tick() }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client -> client.execute { stop() } }
        LevelRenderEvents.END_MAIN.register(LevelRenderEvents.EndMain { draw() })
    }

    fun begin(
        spots: List<Vec3>, yaws: List<Float>, reveals: LongArray, length: Long, centre: Vec3, facing: Vec3, finale: Long,
        gifts: Boolean = true, tint: Vector3f? = null, brightness: Float = 1f, sweep: Boolean = true, confetti: Boolean = true,
    ) {
        stop()
        val side = Vec3(-facing.z, 0.0, facing.x)
        val starting = Show(System.currentTimeMillis(), length, spots, reveals, centre, facing, side, tint, brightness, sweep, confetti)
        if (finale >= 0L) plan(starting, spots[0], finale, FINALE_BURSTS, FINALE_EVERY_MILLIS, 5.0, 8.0, 1.5, 6.0, 4.5, 7.5)
        show = starting
        if (gifts) spots.forEachIndexed { place, spot ->
            Props.place(PropKind.GIFT, spot.x, spot.y + GIFT_ABOVE, spot.z, yaws[place], reveals[place] / 1000.0 + BURST_SECONDS)
        }
    }

    private fun plan(
        show: Show, around: Vec3, from: Long, count: Int, every: Long,
        nearBack: Double, farBack: Double, nearSide: Double, farSide: Double, low: Double, high: Double,
    ) {
        val random = java.util.Random(from)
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
            show.fireworks += Burst(from + index * every, at.x, at.y, at.z, explosion)
        }
    }

    fun stop() {
        show = null
        Props.clear(PropKind.GIFT)
        lights.forEach { it.close() }
    }

    private fun tick() {
        val current = show ?: return
        val now = System.currentTimeMillis() - current.startedAt
        if (now > current.length) {
            stop()
            return
        }
        for (place in current.spots.indices) {
            val reveal = current.reveals[place]
            if (now in (reveal - DRUM_MILLIS) until reveal && now >= current.drumAt) {
                val left = (reveal - now) / DRUM_MILLIS.toFloat()
                current.drumAt = now + (DRUM_FASTEST + (DRUM_SLOWEST - DRUM_FASTEST) * left * left).toLong()
                play(SoundEvents.NOTE_BLOCK_SNARE.value(), 1f + (1f - left) * 0.25f, 0.55f + (1f - left) * 0.35f)
            }
            if (now >= reveal && !current.burst[place]) {
                current.burst[place] = true
                play(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.7f, 1f)
                if (current.confetti) {
                    play(SoundEvents.FIREWORK_ROCKET_BLAST, 1.1f, 0.8f)
                    confetti(current.spots[place])
                } else {
                    play(SoundEvents.BEACON_ACTIVATE, 0.6f, 1f)
                }
            }
        }
        val level = Minecraft.getInstance().level ?: return
        for (burst in current.fireworks) {
            if (burst.fired || now < burst.at) continue
            burst.fired = true
            level.createFireworks(burst.x, burst.y, burst.z, 0.0, 0.0, 0.0, listOf(burst.explosion))
        }
    }

    private fun play(sound: net.minecraft.sounds.SoundEvent, pitch: Float, volume: Float) {
        Minecraft.getInstance().soundManager.play(SimpleSoundInstance.forUI(sound, pitch, volume))
    }

    private fun confetti(spot: Vec3) {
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

    private fun target(current: Show, spot: Spot, now: Long): Pair<Vec3, Vector3f> {
        val seconds = now / 1000.0 + spot.phase
        val wander = current.centre
            .add(current.side.scale(sin(seconds * 1.35) * WANDER_SIDE * spot.side))
            .add(current.facing.scale(cos(seconds * 0.95) * WANDER_DEPTH))
        var focus = wander
        var tint = SWEEP_TINT
        for (place in current.spots.indices) {
            val reveal = current.reveals[place]
            val from = reveal - DRUM_MILLIS
            if (now < from) continue
            val next = current.reveals.filter { it > reveal }.minOrNull()
            val releaseAt = if (next == null) Long.MAX_VALUE else next - DRUM_MILLIS
            if (now >= releaseAt) continue
            val settle = ((now - from) / DRUM_MILLIS.toDouble()).coerceIn(0.0, 1.0)
            val eased = settle * settle * (3.0 - 2.0 * settle)
            val onPlace = current.spots[place].add(0.0, 1.0, 0.0)
            focus = wander.lerp(onPlace, eased)
            tint = if (now < reveal) SWEEP_TINT else current.tint ?: PLACE_TINTS[place.coerceAtMost(PLACE_TINTS.size - 1)]
        }
        return focus to tint
    }

    private fun draw() {
        val current = show ?: return
        val now = System.currentTimeMillis() - current.startedAt
        val fade = if (current.sweep) {
            minOf(now / FADE_MILLIS.toFloat(), (current.length - now) / FADE_MILLIS.toFloat()).coerceIn(0f, 1f)
        } else if (now < current.reveals.min()) 0f else 1f
        if (fade <= 0.01f) return
        for (spot in lights) {
            val source = current.centre
                .add(current.facing.scale(LIGHT_AHEAD))
                .add(current.side.scale(LIGHT_ASIDE * spot.side))
                .add(0.0, LIGHT_UP, 0.0)
            val (focus, tint) = target(current, spot, now)
            val towards = focus.subtract(source)
            val length = towards.length()
            if (length < 1.0e-3) continue
            val axis = Vector3f((towards.x / length).toFloat(), (towards.y / length).toFloat(), (towards.z / length).toFloat())

            spot.retired?.close()
            spot.retired = spot.shaft
            val shaft = ShaftMesh.build(Beam(source.x, source.y, source.z, axis), length + 1.5, SHAFT_DEGREES)
            spot.shaft = shaft
            Spotlights.stageShaft(shaft, Vector4f(tint.x, tint.y, tint.z, fade), SHAFT_GAIN * fade)
            Lanterns.spot(
                source, axis, CONE_RANGE,
                cos(Math.toRadians(CONE_OUTER_DEGREES)).toFloat(),
                cos(Math.toRadians(CONE_INNER_DEGREES)).toFloat(),
                CONE_REACH,
                Vector4f(tint.x * fade, tint.y * fade, tint.z * fade, 1f),
                CONE_LIFT * current.brightness, CONE_GLOW * current.brightness,
            )
        }
    }
}
