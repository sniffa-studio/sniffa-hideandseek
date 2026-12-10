package studio.sniffa.client.border

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.systems.RenderSystem
import java.util.Optional
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.util.ARGB
import net.minecraft.world.attribute.EnvironmentAttributes
import net.minecraft.world.phys.Vec3
import org.joml.Matrix4f
import org.joml.Vector3f
import org.joml.Vector4f
import studio.sniffa.client.zone.DangerZone
import java.util.OptionalDouble

object BorderRenderer {

    private val roundBorder = Layer(dome = true)
    private val dangerZone = Layer(dome = false)

    private var aurora: AuroraMesh? = null

    private val roundSeam = BorderSeam(FROST_RISE)
    private val zoneSeam = BorderSeam()

    private const val ZONE_TINT = 0xFF9FD4FF.toInt()

    private class Shell(val scale: Double, val alpha: Float)

    private val ZONE_SHELLS = listOf(Shell(1.08, 0.35f), Shell(1.0, 0.55f), Shell(0.93, 0.35f))

    private const val FROST_RISE = 4f

    private const val AURORA_DAY = 0.2f

    private const val AURORA_NIGHT_GAIN = 2.2f

    private class Layer(val dome: Boolean) {
        var mesh: BorderMesh? = null

        fun meshFor(ring: BorderZone.Ring): BorderMesh {
            mesh?.let { if (it.scaleFor(ring) != null) return it else it.close() }
            return BorderMesh.build(ring, dome).also { mesh = it }
        }

        fun drop() {
            mesh?.close()
            mesh = null
        }
    }

    fun install() {
        BorderPipeline.install()
        BorderEffects.install()

        LevelRenderEvents.END_MAIN.register(LevelRenderEvents.EndMain {
            val camera = Minecraft.getInstance().gameRenderer.mainCamera().position()

            val ring = BorderZone.current()
            if (ring == null) {
                roundSeam.drop()
                aurora?.close()
                aurora = null
            } else {
                drawAurora(ring, camera)
                draw(roundBorder, BorderPipeline.RING, ring, BorderZone.tint(), camera) {
                    BorderEffects.uniforms(ring, it.columns, camera)
                }
                roundSeam.meshFor(ring, camera)?.let { seam ->
                    pass(BorderPipeline.FROST, seam.vertices, seam.indexCount, ring, BorderZone.tint(), camera, roundSeam.uniforms(seam.reach, BorderZone.motion()), roundSeam.scaleFor(ring))
                }
            }

            val zone = DangerZone.current()
            if (zone == null) {
                dangerZone.drop()
                zoneSeam.drop()
            } else {
                val zoneRing = BorderZone.Ring(zone.centerX, zone.centerZ, zone.radius)
                val zoneMesh = dangerZone.meshFor(zoneRing)
                val zoneScale = zoneMesh.scaleFor(zoneRing) ?: 1.0
                for (shell in ZONE_SHELLS) {
                    val values = zoneUniforms(zoneMesh.columns)
                    values.m23(0f)
                    pass(BorderPipeline.ZONE, zoneMesh.vertices, zoneMesh.indexCount, zoneRing, ZONE_TINT, camera, values, zoneScale * shell.scale, shell.alpha)
                }
                zoneSeam.meshFor(zoneRing, camera)?.let { seam ->
                    pass(BorderPipeline.SEAM, seam.vertices, seam.indexCount, zoneRing, ZONE_TINT, camera, zoneSeam.uniforms(seam.reach, BorderZone.Motion.STATIONARY), zoneSeam.scaleFor(zoneRing))
                }
            }
        })
    }

    private fun draw(
        layer: Layer,
        pipeline: RenderPipeline,
        ring: BorderZone.Ring,
        tint: Int,
        camera: Vec3,
        extras: (BorderMesh) -> Matrix4f,
    ) {
        val current = layer.meshFor(ring)
        val values = extras(current)
        values.m23(if (current.dome) BorderMesh.DOME_BASE.toFloat() else 0f)
        pass(pipeline, current.vertices, current.indexCount, ring, tint, camera, values, current.scaleFor(ring) ?: 1.0)
    }

    private fun drawAurora(ring: BorderZone.Ring, camera: Vec3) {
        val current = aurora?.takeIf { it.scaleFor(ring) != null } ?: run {
            aurora?.close()
            AuroraMesh.build(ring).also { aurora = it }
        }
        if (current.indexCount == 0) return
        val values = Matrix4f().zero()
        values.m23(BorderMesh.DOME_BASE.toFloat())
        pass(BorderPipeline.AURORA, current.vertices, current.indexCount, ring, auroraTint(), camera, values, current.scaleFor(ring) ?: 1.0)
    }

    private fun auroraTint(): Int {
        val client = Minecraft.getInstance()
        val partial = client.deltaTracker.getGameTimeDeltaPartialTick(false)
        val stars = client.gameRenderer.mainCamera().attributeProbe().getValue(EnvironmentAttributes.STAR_BRIGHTNESS, partial) as Float
        val night = (stars * AURORA_NIGHT_GAIN).coerceIn(0f, 1f)
        val level = (255f * (AURORA_DAY + (1f - AURORA_DAY) * night)).toInt()
        return ARGB.color(255, level, level, level)
    }

    private fun zoneUniforms(columns: Int): Matrix4f {
        val values = FloatArray(16)
        values[0] = DangerZone.secondsLeft().toFloat()
        values[12] = columns.toFloat()
        return Matrix4f().set(values)
    }

    private fun pass(
        pipeline: RenderPipeline,
        vertices: GpuBuffer,
        indexCount: Int,
        ring: BorderZone.Ring,
        tint: Int,
        camera: Vec3,
        extras: Matrix4f,
        scale: Double,
        alpha: Float = 1f,
    ) {
        extras.m13(scale.toFloat())
        val client = Minecraft.getInstance()

        val weather = client.levelRenderer.weatherTarget()
        val target = weather ?: client.gameRenderer.mainRenderTarget()

        val colour = target.colorTextureView ?: return
        val depth = target.depthTextureView ?: return

        val offset = Vector3f(
            (ring.centerX - camera.x).toFloat(),
            (-camera.y).toFloat(),
            (ring.centerZ - camera.z).toFloat(),
        )

        val transform = RenderSystem.getDynamicUniforms().writeTransform(
            RenderSystem.getModelViewMatrixCopy(),
            Vector4f(
                ARGB.red(tint) / 255f,
                ARGB.green(tint) / 255f,
                ARGB.blue(tint) / 255f,
                alpha,
            ),
            offset,
            extras,
        )

        val indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS)

        RenderSystem.getDevice().createCommandEncoder().createRenderPass(
            { "sniffa border" },
            colour,
            Optional.empty(),
            depth,
            OptionalDouble.empty(),
        ).use { pass ->
            pass.setPipeline(pipeline)
            RenderSystem.bindDefaultUniforms(pass)
            pass.setUniform("DynamicTransforms", transform)
            pass.setIndexBuffer(indices.getBuffer(indexCount), indices.type())
            pass.setVertexBuffer(0, vertices.slice())
            pass.drawIndexed(indexCount, 1, 0, 0, 0)
        }
    }
}
