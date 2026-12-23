package studio.sniffa.hideandseek.client.winter.weather

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.DepthStencilState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.platform.CompareOp
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.core.particles.ParticleTypes
import org.joml.Matrix4f
import org.joml.Vector3f
import org.joml.Vector4f
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.render.QuadPass
import studio.sniffa.hideandseek.client.winter.post.WinterPost
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

object SnowClouds {

    private const val PUFFS = 340
    private const val SMALLEST = 2.4f
    private const val LARGEST = 4.4f
    private const val SWAY = 0.35
    private const val FLAKES_PER_TICK = 6
    private const val GROW_MILLIS = 600L
    private const val THIN_MILLIS = 1500L
    private const val INSIDE_ALPHA = 0.94f
    private const val EDGE_SHARE = 0.35f
    private const val DRIFT = 0.02
    private const val HIDE_SHARE = 0.8
    private const val INSIDE_EVERY = 5
    private const val SLOW_EVERY = 2

    private class Puff(val dx: Double, val dy: Double, val dz: Double, val size: Float, val seed: Float, val light: Float, val phase: Double)

    private class Cloud(val x: Double, val y: Double, val z: Double, val radius: Double, val bornAt: Long, val endsAt: Long,
                        val puffs: List<Puff>)

    private val PIPELINE: RenderPipeline = RenderPipeline.builder()
        .withLocation(HideAndSeek.id("pipeline/snowcloud"))
        .withVertexShader(HideAndSeek.id("core/snowcloud"))
        .withFragmentShader(HideAndSeek.id("core/snowcloud"))
        .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.GLOBALS)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
        .withCull(false)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .build()

    private val clouds = CopyOnWriteArrayList<Cloud>()

    fun install() {
        RenderPipelines.register(PIPELINE)
        LevelRenderEvents.END_MAIN.register(LevelRenderEvents.EndMain { drawPuffs() })
        ClientTickEvents.END_CLIENT_TICK.register { client -> tick(client) }
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, HideAndSeek.id("snow_cloud")) { graphics, _ ->
            draw(graphics)
        }
    }

    fun accept(x: Double, y: Double, z: Double, radius: Float, seconds: Int) {
        val now = System.currentTimeMillis()
        val random = Random(now)
        val puffs = List(PUFFS) {
            val u = random.nextDouble()
            val theta = random.nextDouble() * Math.PI * 2.0
            val phi = Math.acos(2.0 * random.nextDouble() - 1.0)
            val r = radius * 0.78 * cbrt(u)
            Puff(r * sin(phi) * cos(theta), r * cos(phi) * 0.7, r * sin(phi) * sin(theta),
                SMALLEST + random.nextFloat() * (LARGEST - SMALLEST), random.nextFloat(), 0.86f + random.nextFloat() * 0.14f,
                random.nextDouble() * Math.PI * 2.0)
        }
        clouds.add(Cloud(x, y, z, radius.toDouble(), now, now + seconds * 1000L, puffs))
    }

    fun forget() {
        clouds.clear()
    }

    @JvmStatic
    fun hides(x: Double, y: Double, z: Double): Boolean {
        if (clouds.isEmpty()) return false
        val camera = Minecraft.getInstance().gameRenderer.mainCamera().position()
        val now = System.currentTimeMillis()
        return clouds.any { cloud ->
            val core = cloud.radius * HIDE_SHARE
            strength(cloud, now) > 0.5f
                && inside(cloud, x, y, z, core)
                && !inside(cloud, camera.x, camera.y, camera.z, core)
        }
    }

    private fun inside(cloud: Cloud, x: Double, y: Double, z: Double, reach: Double): Boolean {
        val dx = x - cloud.x
        val dy = (y - cloud.y) / 0.7
        val dz = z - cloud.z
        return dx * dx + dy * dy + dz * dz < reach * reach
    }

    private fun covering(cloud: Cloud, x: Double, y: Double, z: Double): Float {
        val dx = x - cloud.x
        val dy = (y - cloud.y) / 0.7
        val dz = z - cloud.z
        val depth = 1.0 - sqrt(dx * dx + dy * dy + dz * dz) / cloud.radius
        return (depth / EDGE_SHARE).coerceIn(0.0, 1.0).toFloat()
    }

    private fun strength(cloud: Cloud, now: Long): Float {
        val grow = ((now - cloud.bornAt).toFloat() / GROW_MILLIS).coerceIn(0f, 1f)
        val thin = ((cloud.endsAt - now).toFloat() / THIN_MILLIS).coerceIn(0f, 1f)
        return minOf(grow, thin)
    }

    private fun tick(client: Minecraft) {
        val now = System.currentTimeMillis()
        clouds.removeIf { now >= it.endsAt }
        val level = client.level ?: return
        val random = level.random
        for (cloud in clouds) {
            val strength = strength(cloud, now)
            repeat((FLAKES_PER_TICK * strength).toInt()) {
                val x = cloud.x + (random.nextDouble() * 2.0 - 1.0) * cloud.radius
                val y = cloud.y + (random.nextDouble() * 2.0 - 1.0) * cloud.radius * 0.7
                val z = cloud.z + (random.nextDouble() * 2.0 - 1.0) * cloud.radius
                level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, (random.nextDouble() - 0.5) * DRIFT, -DRIFT, (random.nextDouble() - 0.5) * DRIFT)
            }
        }
    }

    private fun drawPuffs() {
        if (clouds.isEmpty()) return
        val client = Minecraft.getInstance()
        val view = client.gameRenderer.mainCamera()
        val camera = view.position()
        val left = view.leftVector()
        val up = view.upVector()
        val now = System.currentTimeMillis()
        val seconds = now / 1000.0

        class Placed(val x: Float, val y: Float, val z: Float, val size: Float, val seed: Float, val light: Float, val fade: Float, val far: Float)
        val placed = ArrayList<Placed>()
        for (cloud in clouds) {
            val strength = strength(cloud, now)
            val grow = 0.45f + 0.55f * strength
            val every = when {
                covering(cloud, camera.x, camera.y, camera.z) * strength >= 1f -> INSIDE_EVERY
                WinterPost.quality != WinterPost.Quality.HIGH -> SLOW_EVERY
                else -> 1
            }
            for (index in cloud.puffs.indices step every) {
                val puff = cloud.puffs[index]
                val sway = sin(seconds * 0.6 + puff.phase) * SWAY
                val x = (cloud.x + puff.dx * grow + sway - camera.x).toFloat()
                val y = (cloud.y + puff.dy * grow + sway * 0.4 - camera.y).toFloat()
                val z = (cloud.z + puff.dz * grow + cos(seconds * 0.5 + puff.phase) * SWAY - camera.z).toFloat()
                placed.add(Placed(x, y, z, puff.size * grow, puff.seed, puff.light, strength, x * x + y * y + z * z))
            }
        }
        placed.sortByDescending { it.far }

        val format = DefaultVertexFormat.POSITION_TEX_COLOR
        ByteBufferBuilder(format.vertexSize * 4 * placed.size).use { storage ->
            val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, format)
            for (p in placed) {
                val h = p.size / 2f
                val lx = left.x() * h; val ly = left.y() * h; val lz = left.z() * h
                val ux = up.x() * h; val uy = up.y() * h; val uz = up.z() * h
                builder.addVertex(p.x + lx - ux, p.y + ly - uy, p.z + lz - uz).setUv(0f, 1f).setColor(p.seed, p.light, 0f, p.fade)
                builder.addVertex(p.x - lx - ux, p.y - ly - uy, p.z - lz - uz).setUv(1f, 1f).setColor(p.seed, p.light, 0f, p.fade)
                builder.addVertex(p.x - lx + ux, p.y - ly + uy, p.z - lz + uz).setUv(1f, 0f).setColor(p.seed, p.light, 0f, p.fade)
                builder.addVertex(p.x + lx + ux, p.y + ly + uy, p.z + lz + uz).setUv(0f, 0f).setColor(p.seed, p.light, 0f, p.fade)
            }
            builder.buildOrThrow().use { mesh ->
                RenderSystem.getDevice().createBuffer({ "sniffa snow cloud" }, GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer()).use { vertices ->
                    pass(vertices, placed.size * 6)
                }
            }
        }
    }

    private fun pass(vertices: GpuBuffer, indexCount: Int) {
        val client = Minecraft.getInstance()
        val target = client.levelRenderer.weatherTarget() ?: client.gameRenderer.mainRenderTarget()
        val colour = target.colorTextureView ?: return
        val depth = target.depthTextureView ?: return
        val transform = RenderSystem.getDynamicUniforms().writeTransform(
            RenderSystem.getModelViewMatrixCopy(), Vector4f(1f, 1f, 1f, 1f), Vector3f(), Matrix4f())
        QuadPass.draw(
            "sniffa snow cloud",
            PIPELINE,
            colour,
            depth,
            transform,
            vertices.slice(),
            indexCount,
        )
    }

    private fun draw(graphics: GuiGraphicsExtractor) {
        if (clouds.isEmpty()) return
        val client = Minecraft.getInstance()
        val eye = client.gameRenderer.mainCamera().position()
        val now = System.currentTimeMillis()
        var thickest = 0f
        for (cloud in clouds) {
            thickest = maxOf(thickest, covering(cloud, eye.x, eye.y, eye.z) * strength(cloud, now))
        }
        if (thickest <= 0f) return
        val alpha = (thickest * INSIDE_ALPHA * 255f).toInt().coerceIn(0, 255)
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), (alpha shl 24) or 0xE8F0FA)
    }
}
