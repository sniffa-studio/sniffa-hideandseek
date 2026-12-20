package studio.sniffa.hideandseek.client.cinema.stage

import net.minecraft.world.phys.Vec3
import org.joml.Vector3f
import org.joml.Vector4f
import studio.sniffa.hideandseek.client.cinema.stage.StageShow.Companion.DRUM_MILLIS
import studio.sniffa.hideandseek.client.light.beam.Beam
import studio.sniffa.hideandseek.client.light.beam.ShaftMesh
import studio.sniffa.hideandseek.client.light.beam.Spotlights
import studio.sniffa.hideandseek.client.light.lamp.Lanterns
import studio.sniffa.hideandseek.client.math.Easing.smooth
import kotlin.math.cos
import kotlin.math.sin

object StageSpotlights {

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

    private val PLACE_TINTS = arrayOf(
        Vector3f(1f, 0.86f, 0.52f),
        Vector3f(0.86f, 0.92f, 1f),
        Vector3f(1f, 0.74f, 0.5f),
    )
    private val SWEEP_TINT = Vector3f(1f, 0.93f, 0.8f)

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

    private val lights = listOf(Spot(1.0, 0.0), Spot(-1.0, 1.9))

    fun close() {
        lights.forEach { it.close() }
    }

    fun draw(current: StageShow) {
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

    private fun target(current: StageShow, spot: Spot, now: Long): Pair<Vec3, Vector3f> {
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
            val eased = smooth(settle)
            val onPlace = current.spots[place].add(0.0, 1.0, 0.0)
            focus = wander.lerp(onPlace, eased)
            tint = if (now < reveal) SWEEP_TINT else current.tint ?: PLACE_TINTS[place.coerceAtMost(PLACE_TINTS.size - 1)]
        }
        return focus to tint
    }
}
