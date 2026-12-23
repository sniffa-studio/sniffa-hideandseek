package studio.sniffa.hideandseek.client.border.mesh

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import studio.sniffa.hideandseek.client.border.BorderZone
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class AuroraMesh private constructor(
    val vertices: GpuBuffer,
    val indexCount: Int,
    val ring: BorderZone.Ring,
    val size: Double,
) : AutoCloseable {

    fun scaleFor(other: BorderZone.Ring): Double? {
        if (ring.centerX != other.centerX || ring.centerZ != other.centerZ || ring.radius <= 0.0) return null
        val scale = other.radius / ring.radius
        return if (scale in LEAST_SCALE..MOST_SCALE) scale else null
    }

    override fun close() {
        vertices.close()
    }

    private class Arc(
        val from: Double,
        val span: Double,
        val reach: Double,
        val bottom: Double,
        val height: Double,
        val folds: Double,
        val strength: Float,
    )

    companion object {

        private const val SEED_SPACING = 10000.0
        private const val COORDINATES = 100.0

        private const val LEAST_SCALE = 0.45
        private const val MOST_SCALE = 2.2
        private const val LEAST_SIZE = 150.0

        private const val TAU = 2.0 * Math.PI

        private const val SEGMENTS = 128
        private const val FOLD_REACH = 0.07
        private const val FOLD_TURN = 0.075

        private val ARCS = listOf(
            Arc(0.1, 1.9, 1.35, 0.28, 1.05, 3.0, 1f),
            Arc(2.3, 1.8, 1.45, 0.34, 1.15, 2.6, 0.95f),
            Arc(4.35, 1.75, 1.4, 0.3, 1.1, 2.8, 1f),
            Arc(1.2, 1.7, 1.75, 0.4, 1.0, 3.4, 0.6f),
            Arc(3.4, 1.6, 1.8, 0.36, 1.05, 3.2, 0.6f),
            Arc(5.5, 1.6, 1.75, 0.42, 0.95, 3.6, 0.55f),
        )

        fun build(ring: BorderZone.Ring): AuroraMesh {
            val format = DefaultVertexFormat.POSITION_TEX_COLOR
            val size = ring.radius.coerceAtLeast(LEAST_SIZE)
            val quads = ARCS.size * SEGMENTS

            ByteBufferBuilder(format.vertexSize * 4 * quads).use { storage ->
                val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)

                ARCS.forEachIndexed { index, arc -> addArc(builder, index, arc, size) }

                builder.buildOrThrow().use {
                    val buffer = RenderSystem.getDevice().createBuffer(
                        { "sniffa aurora" },
                        GpuBuffer.USAGE_VERTEX,
                        it.vertexBuffer(),
                    )
                    return AuroraMesh(buffer, quads * 6, ring, size)
                }
            }
        }

        private fun addArc(builder: BufferBuilder, index: Int, arc: Arc, size: Double) {
            val seed = index * SEED_SPACING
            val bottom = (BorderMesh.DOME_BASE + arc.bottom * size).toFloat()
            val top = (BorderMesh.DOME_BASE + (arc.bottom + arc.height) * size).toFloat()

            fun at(step: Int): DoubleArray {
                val s = step.toDouble() / SEGMENTS
                val fold = s * TAU * arc.folds + index * 1.7
                val angle = arc.from + s * arc.span + sin(fold) * FOLD_TURN
                val reach = arc.reach * size * (1.0 + (cos(fold) + 0.5 * sin(fold * 0.43 + index)) * FOLD_REACH)
                return doubleArrayOf(cos(angle) * reach, sin(angle) * reach, s, angle)
            }

            fun vertex(point: DoubleArray, y: Float, travelled: Double, v: Float) {
                builder.addVertex(point[0].toFloat(), y, point[1].toFloat())
                    .setUv((seed + travelled).toFloat(), v)
                    .setColor((cos(point[3]) * 0.5 + 0.5).toFloat(), (sin(point[3]) * 0.5 + 0.5).toFloat(), arc.strength, point[2].toFloat())
            }

            var travelled = 0.0
            var from = at(0)
            for (step in 1..SEGMENTS) {
                val to = at(step)
                val next = travelled + hypot(to[0] - from[0], to[1] - from[1]) / size * COORDINATES
                vertex(from, bottom, travelled, 0f)
                vertex(to, bottom, next, 0f)
                vertex(to, top, next, 1f)
                vertex(from, top, travelled, 1f)
                travelled = next
                from = to
            }
        }
    }
}
