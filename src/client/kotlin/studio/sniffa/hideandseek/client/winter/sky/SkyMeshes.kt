package studio.sniffa.hideandseek.client.winter.sky

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import org.joml.Vector3f
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object SkyMeshes {

    class Mesh(val vertices: GpuBuffer, val indexCount: Int)

    private const val STAR_COUNT = 5200
    private const val BAND_STARS = 2000
    private const val BRIGHT_STARS = 130
    private const val BRIGHT_REACH = 6f
    private const val STAR_DISTANCE = 100f
    private const val STAR_SEED = 0x5EA5DL

    private const val BAND_STEPS = 64
    private const val BAND_HALF_WIDTH = 0.34f
    private const val BAND_STAR_SPREAD = 0.12
    private val BAND_POLE = Vector3f(0.59f, 0.64f, 0.49f).normalize()

    private const val HAZE_RADIUS = 90f
    private const val HAZE_STEPS = 48
    private val HAZE_RINGS = floatArrayOf(-30f, -12f, -6f, -3f, -1f, 0f, 1f, 2.5f, 4.5f, 7f, 10f, 14f, 19f, 25f, 33f, 43f, 56f, 70f)

    private val CORNERS = listOf(-1f to -1f, 1f to -1f, 1f to 1f, -1f to 1f)

    fun stars(): Mesh {
        val random = Random(STAR_SEED)
        val format = DefaultVertexFormat.POSITION_TEX_COLOR
        ByteBufferBuilder(format.vertexSize * 4 * (STAR_COUNT + BAND_STEPS)).use { storage ->
            val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)
            addBand(builder)
            repeat(STAR_COUNT) { index ->
                val centre = if (index < BAND_STARS) bandDirection(random) else skyDirection(random)
                addStar(builder, random, centre, index >= STAR_COUNT - BRIGHT_STARS)
            }
            builder.buildOrThrow().use { mesh ->
                val indexCount = mesh.drawState().indexCount()
                return Mesh(RenderSystem.getDevice().createBuffer({ "sniffa winter stars" }, GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer()), indexCount)
            }
        }
    }

    private fun skyDirection(random: Random): Vector3f {
        while (true) {
            val x = random.nextFloat() * 2f - 1f
            val y = random.nextFloat() * 2f - 1f
            val z = random.nextFloat() * 2f - 1f
            val length = x * x + y * y + z * z
            if (length > 0.01f && length < 1f) return Vector3f(x, y, z).normalize()
        }
    }

    private fun bandDirection(random: Random): Vector3f =
        bandPoint(random.nextDouble() * 2.0 * PI, (random.nextGaussian() * BAND_STAR_SPREAD).toFloat()).normalize()

    private fun bandPoint(angle: Double, across: Float): Vector3f {
        val side = Vector3f(BAND_POLE).cross(0f, 1f, 0f).normalize()
        val ahead = Vector3f(BAND_POLE).cross(side).normalize()
        return side.mul(cos(angle).toFloat()).add(ahead.mul(sin(angle).toFloat())).add(Vector3f(BAND_POLE).mul(across))
    }

    private fun addBand(builder: BufferBuilder) {
        for (step in 0 until BAND_STEPS) {
            val from = step / BAND_STEPS.toFloat()
            val to = (step + 1) / BAND_STEPS.toFloat()
            bandVertex(builder, from, -1f)
            bandVertex(builder, to, -1f)
            bandVertex(builder, to, 1f)
            bandVertex(builder, from, 1f)
        }
    }

    private fun bandVertex(builder: BufferBuilder, share: Float, side: Float) {
        val point = bandPoint(share * 2.0 * PI, side * BAND_HALF_WIDTH).mul(STAR_DISTANCE)
        builder.addVertex(point.x, point.y, point.z).setUv(share, side).setColor(1f, 1f, 1f, 1f)
    }

    private fun addStar(builder: BufferBuilder, random: Random, centre: Vector3f, bright: Boolean) {
        val size = if (bright) 0.17f + random.nextFloat() * 0.13f else 0.12f + random.nextFloat() * 0.09f
        val glow = if (bright) 0.8f + random.nextFloat() * 0.2f else 0.32f + 0.6f * random.nextFloat().let { it * it }
        val warmth = random.nextFloat()
        val red = glow * (if (warmth > 0.85f) 1f else 0.6f + 0.35f * warmth)
        val green = glow * (if (warmth > 0.85f) 0.88f else 0.78f + 0.16f * warmth)
        val blue = glow * (if (warmth > 0.85f) 0.72f else 1f)
        val phase = if (bright) 0.55f + random.nextFloat() * 0.35f else random.nextFloat() * 0.45f
        val reach = if (bright) BRIGHT_REACH else 1f
        val pole = if (abs(centre.y) > 0.95f) Vector3f(1f, 0f, 0f) else Vector3f(0f, 1f, 0f)
        val right = Vector3f(centre).cross(pole).normalize().mul(size * reach)
        val up = Vector3f(centre).cross(right).normalize().mul(size * reach)
        centre.mul(STAR_DISTANCE)
        for ((u, v) in CORNERS) {
            builder.addVertex(centre.x + right.x * u + up.x * v, centre.y + right.y * u + up.y * v, centre.z + right.z * u + up.z * v)
                .setUv(u * reach, v * reach)
                .setColor(red, green, blue, phase)
        }
    }

    fun halo(): GpuBuffer {
        val format = DefaultVertexFormat.POSITION_TEX
        ByteBufferBuilder(format.vertexSize * 4).use { storage ->
            val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)
            for ((u, v) in CORNERS) builder.addVertex(u, 0f, v).setUv(u, v)
            builder.buildOrThrow().use { mesh ->
                return RenderSystem.getDevice().createBuffer({ "sniffa moon halo" }, GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer())
            }
        }
    }

    fun haze(): Mesh {
        val format = DefaultVertexFormat.POSITION_TEX
        val quads = HAZE_STEPS * (HAZE_RINGS.size - 1)
        ByteBufferBuilder(format.vertexSize * 4 * quads).use { storage ->
            val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)
            for (step in 0 until HAZE_STEPS) {
                val a0 = step * 2.0 * PI / HAZE_STEPS
                val a1 = (step + 1) * 2.0 * PI / HAZE_STEPS
                for (ring in 0 until HAZE_RINGS.size - 1) {
                    val e0 = HAZE_RINGS[ring]
                    val e1 = HAZE_RINGS[ring + 1]
                    hazeVertex(builder, a0, e0)
                    hazeVertex(builder, a1, e0)
                    hazeVertex(builder, a1, e1)
                    hazeVertex(builder, a0, e1)
                }
            }
            builder.buildOrThrow().use { mesh ->
                val indexCount = mesh.drawState().indexCount()
                return Mesh(RenderSystem.getDevice().createBuffer({ "sniffa sky haze" }, GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer()), indexCount)
            }
        }
    }

    private fun hazeVertex(builder: BufferBuilder, azimuth: Double, elevation: Float) {
        val tilt = Math.toRadians(elevation.toDouble())
        val flat = cos(tilt) * HAZE_RADIUS
        builder.addVertex((cos(azimuth) * flat).toFloat(), (sin(tilt) * HAZE_RADIUS).toFloat(), (sin(azimuth) * flat).toFloat())
            .setUv(elevation, 0f)
    }
}
