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

    private const val STAR_COUNT = 3400
    private const val STAR_DISTANCE = 100f
    private const val STAR_SEED = 0x5EA5DL

    private const val HAZE_RADIUS = 90f
    private const val HAZE_STEPS = 48
    private val HAZE_RINGS = floatArrayOf(-30f, -12f, -6f, -3f, -1f, 0f, 1f, 2.5f, 4.5f, 7f, 10f, 14f, 19f, 25f, 33f, 43f, 56f, 70f)

    private val CORNERS = listOf(-1f to -1f, 1f to -1f, 1f to 1f, -1f to 1f)

    fun stars(): Mesh {
        val random = Random(STAR_SEED)
        val format = DefaultVertexFormat.POSITION_TEX_COLOR
        ByteBufferBuilder(format.vertexSize * 4 * STAR_COUNT).use { storage ->
            val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)
            var placed = 0
            while (placed < STAR_COUNT) {
                val x = random.nextFloat() * 2f - 1f
                val y = random.nextFloat() * 2f - 1f
                val z = random.nextFloat() * 2f - 1f
                val length = x * x + y * y + z * z
                if (length <= 0.01f || length >= 1f) continue
                val centre = Vector3f(x, y, z).normalize()
                val bright = random.nextFloat() < 0.06f
                val size = if (bright) 0.26f + random.nextFloat() * 0.1f else 0.13f + random.nextFloat() * 0.08f
                val glow = if (bright) 0.85f + random.nextFloat() * 0.15f else 0.32f + 0.5f * random.nextFloat().let { it * it }
                val warmth = random.nextFloat()
                val red = glow * (if (warmth > 0.88f) 1f else 0.86f)
                val green = glow * (if (warmth > 0.88f) 0.94f else 0.91f)
                val blue = glow * (if (warmth > 0.88f) 0.86f else 1f)
                val phase = random.nextFloat()
                val pole = if (abs(centre.y) > 0.95f) Vector3f(1f, 0f, 0f) else Vector3f(0f, 1f, 0f)
                val right = Vector3f(centre).cross(pole).normalize().mul(size)
                val up = Vector3f(centre).cross(right).normalize().mul(size)
                centre.mul(STAR_DISTANCE)
                for ((u, v) in CORNERS) {
                    builder.addVertex(centre.x + right.x * u + up.x * v, centre.y + right.y * u + up.y * v, centre.z + right.z * u + up.z * v)
                        .setUv(u, v)
                        .setColor(red, green, blue, phase)
                }
                placed++
            }
            builder.buildOrThrow().use { mesh ->
                val indexCount = mesh.drawState().indexCount()
                return Mesh(RenderSystem.getDevice().createBuffer({ "sniffa winter stars" }, GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer()), indexCount)
            }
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
