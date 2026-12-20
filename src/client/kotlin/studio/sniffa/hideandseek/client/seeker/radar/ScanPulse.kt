package studio.sniffa.hideandseek.client.seeker.radar

import com.mojang.blaze3d.buffers.GpuBufferSlice
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.textures.GpuTextureView
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.world.phys.Vec3
import org.joml.Matrix4f
import org.joml.Vector3f
import org.joml.Vector4f
import studio.sniffa.hideandseek.client.prop.Prop
import studio.sniffa.hideandseek.client.prop.Props
import studio.sniffa.hideandseek.client.render.CameraSpace
import studio.sniffa.hideandseek.client.render.QuadPass
import studio.sniffa.hideandseek.client.render.Samplers
import studio.sniffa.hideandseek.client.seeker.radar.render.ScanPipeline
import studio.sniffa.hideandseek.client.seeker.radar.render.ScanQuad

object ScanPulse {

    private const val TRAVEL_MILLIS = 2600f

    private const val WAVES = 3
    private const val SPACING = 10.0f

    private const val THICKNESS = 0.9f

    private const val FLASH_STRENGTH = 0.35f
    private const val FLASH_MILLIS = 130f

    private val COLOUR = Vector3f(0.95f, 0.16f, 0.2f)

    private const val ECHO_SPREAD = 0.35f

    private const val BLINK_SECONDS = 0.45f

    private const val ECHO_BLINK_DROP = 0.25f

    private const val HIT_SECONDS = 1.4f

    private const val MOST_HITS = 4

    @Volatile
    private var source: Prop? = null

    @Volatile
    private var lastOrigin: Vec3? = null

    @Volatile
    private var origin: Vec3? = null

    @Volatile
    private var range = 0.0f

    @Volatile
    private var startedAt = 0L

    private var quad: ScanQuad? = null


    fun cast(x: Double, y: Double, z: Double, range: Int) {
        val rudolph = Props.radarNear(x, y, z)
        this.source = rudolph
        this.origin = rudolph?.let { Props.nose(it) } ?: Vec3(x, y, z)
        this.lastOrigin = this.origin
        this.range = range.toFloat()
        this.startedAt = System.currentTimeMillis()
    }

    fun forget() {
        origin = null
        lastOrigin = null
        source = null
        startedAt = 0L
    }

    fun blink(prop: Prop): Float {
        if (prop !== source || origin == null) {
            return 0f
        }
        val elapsed = (System.currentTimeMillis() - startedAt) / 1000f
        var strongest = 0f
        for (echo in 0 until WAVES) {
            val since = elapsed - waveStart(echo)
            if (since < 0f || since > BLINK_SECONDS) {
                continue
            }
            val fading = 1f - since / BLINK_SECONDS
            strongest = maxOf(strongest, fading * fading * (1f - ECHO_BLINK_DROP * echo))
        }
        return strongest
    }

    private fun waveStart(echo: Int): Float =
        TRAVEL_MILLIS / 1000f * SPACING * echo * (1f + ECHO_SPREAD * echo) / range.coerceAtLeast(1f)

    fun install() {
        ScanPipeline.install()

        LevelRenderEvents.END_MAIN.register(LevelRenderEvents.EndMain {
            draw()
        })
    }

    fun inFlight(): Wave? {
        val centre = origin ?: return null

        val elapsed = (System.currentTimeMillis() - startedAt).toFloat()

        val life = TRAVEL_MILLIS * (1f + WAVES * SPACING / range.coerceAtLeast(1f))
        if (elapsed > life) {
            return null
        }

        val leading = elapsed / TRAVEL_MILLIS * range

        val fade = (1f - (elapsed / life - 0.5f) / 0.5f).coerceIn(0f, 1f)

        val flash = 1f + FLASH_STRENGTH * (1f - (elapsed / FLASH_MILLIS)).coerceIn(0f, 1f)

        return Wave(
            origin = centre,
            radius = leading,
            speed = range / (TRAVEL_MILLIS / 1000f),
            strength = fade * flash,
            seconds = elapsed / 1000f,
        )
    }

    data class Wave(
        val origin: Vec3,
        val radius: Float,
        val speed: Float,
        val strength: Float,
        val seconds: Float,
    )

    private fun draw() {
        val client = Minecraft.getInstance()
        val level = client.level ?: return

        val wave = inFlight()
        if (wave != null) {
            ScanTags.track(level)
        }

        val now = System.currentTimeMillis()
        val pulses = recentHits(now)

        if (wave == null && pulses.isEmpty()) {
            origin = null
            return
        }

        val centre = wave?.origin ?: lastOrigin ?: return
        val leading = wave?.radius ?: -1f
        val strength = wave?.strength ?: 0f
        if (wave != null && strength <= 0f && pulses.isEmpty()) return

        val camera = client.gameRenderer.mainCamera().position()

        val target = client.gameRenderer.mainRenderTarget()
        val colour = target.colorTextureView ?: return
        val depth = target.depthTextureView ?: return

        val current = quad ?: ScanQuad.build().also { quad = it }

        val view = RenderSystem.getModelViewMatrixCopy()

        val viewOrigin = CameraSpace.offset(centre.x, centre.y, centre.z, camera).mulPosition(view)

        val up = view.transformDirection(Vector3f(0f, 1f, 0f)).normalize()

        val partialTick = client.deltaTracker.getGameTimeDeltaPartialTick(false)
        val hits = hitColumns(level, pulses, camera, view, now, partialTick)
        val parameters = parameters(leading, now, up)

        val transform = RenderSystem.getDynamicUniforms().writeTransform(
            hits,
            Vector4f(COLOUR.x, COLOUR.y, COLOUR.z, strength),
            viewOrigin,
            parameters,
        )

        ping(colour, depth, transform, current)
    }

    private fun ping(colour: GpuTextureView, depth: GpuTextureView, transform: GpuBufferSlice, current: ScanQuad) {
        QuadPass.draw(
            "sniffa sonar",
            ScanPipeline.PING,
            colour,
            null,
            transform,
            current.vertices.slice(),
            current.indexCount,
            bind = { pass ->
                pass.bindTexture("DepthSampler", depth, Samplers.nearest)
            },
        )
    }

    private fun recentHits(now: Long): List<Map.Entry<Int, Long>> =
        ScanTags.reached().entries
            .filter { (now - it.value) / 1000f in 0f..HIT_SECONDS }
            .sortedByDescending { it.value }
            .take(MOST_HITS)

    private fun hitColumns(
        level: ClientLevel, pulses: List<Map.Entry<Int, Long>>, camera: Vec3, view: Matrix4f, now: Long, partialTick: Float,
    ): Matrix4f {
        val hits = Matrix4f().zero()
        for (slot in 0 until MOST_HITS) {
            hits.setColumn(slot, Vector4f(0f, 0f, 0f, -1f))
        }
        pulses.forEachIndexed { slot, (id, reachedAt) ->
            val hider = level.getEntity(id) ?: return@forEachIndexed
            val feet = hider.getPosition(partialTick)
            val at = CameraSpace.offset(feet.x, feet.y, feet.z, camera).mulPosition(view)
            hits.setColumn(slot, Vector4f(at.x, at.y, at.z, (now - reachedAt) / 1000f))
        }
        return hits
    }

    private fun parameters(leading: Float, now: Long, up: Vector3f): Matrix4f =
        Matrix4f()
            .m00(leading).m01(SPACING).m02(THICKNESS).m03(range)
            .m10((now - startedAt) / 1000f)
            .m11(if (RenderSystem.getDevice().deviceInfo.isZZeroToOne) 1f else 0f)
            .m20(up.x).m21(up.y).m22(up.z)
}
