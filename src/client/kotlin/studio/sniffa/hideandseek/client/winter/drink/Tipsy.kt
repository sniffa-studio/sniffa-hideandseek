package studio.sniffa.hideandseek.client.winter.drink

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.pipeline.BindGroupLayout
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.RenderPipelines
import org.joml.Matrix4f
import org.joml.Vector3f
import org.joml.Vector4f
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.render.QuadPass
import studio.sniffa.hideandseek.client.render.Samplers
import studio.sniffa.hideandseek.client.render.SceneCopy
import studio.sniffa.hideandseek.client.setup.Switches
import studio.sniffa.hideandseek.net.payload.round.player.TipsyPayload
import kotlin.math.sin

object Tipsy {

    private const val TICK_MILLIS = 50L
    private const val RISE_MILLIS = 700f
    private const val SETTLE_MILLIS = 1200f
    private const val SWAY_YAW_DEGREES = 11.0
    private const val SWAY_PITCH_DEGREES = 5.5
    private const val SWAY_YAW_SPEED = 1.7
    private const val SWAY_PITCH_SPEED = 2.6
    private const val MOUSE_UNITS_PER_DEGREE = 1.0 / 0.15

    private val PIPELINE: RenderPipeline = RenderPipeline.builder()
        .withLocation(HideAndSeek.id("pipeline/tipsy"))
        .withVertexShader(HideAndSeek.id("core/tipsy"))
        .withFragmentShader(HideAndSeek.id("core/tipsy"))
        .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
        .withBindGroupLayout(BindGroupLayout.builder().withSampler("SceneSampler").build())
        .withVertexBinding(0, DefaultVertexFormat.POSITION)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withCull(false)
        .build()

    private val scene = SceneCopy("sniffa tipsy copy")
    private var quad: GpuBuffer? = null

    @Volatile
    private var startedAt = 0L

    @Volatile
    private var endsAt = 0L

    private var swayYaw = 0.0
    private var swayPitch = 0.0

    fun install() {
        RenderPipelines.register(PIPELINE)
        ClientPlayNetworking.registerGlobalReceiver(TipsyPayload.TYPE) { payload, _ -> start(payload.ticks * TICK_MILLIS) }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client ->
            client.execute {
                endsAt = 0L
                SwappedKeys.clear()
            }
        }
        LevelRenderEvents.END_MAIN.register(LevelRenderEvents.EndMain { draw() })
    }

    private fun start(millis: Long) {
        val now = System.currentTimeMillis()
        if (now >= endsAt) {
            startedAt = now
            swayYaw = 0.0
            swayPitch = 0.0
        }
        endsAt = maxOf(endsAt, now + millis)
        SwappedKeys.holdUntil(endsAt)
    }

    private fun strength(now: Long): Float {
        if (now >= endsAt) return 0f
        val rise = ((now - startedAt) / RISE_MILLIS).coerceIn(0f, 1f)
        val settle = ((endsAt - now) / SETTLE_MILLIS).coerceIn(0f, 1f)
        return minOf(rise, settle)
    }

    private fun quad(): GpuBuffer = quad ?: ByteBufferBuilder(DefaultVertexFormat.POSITION.vertexSize * 4).use { storage ->
        val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION)
        builder.addVertex(-1f, -1f, 0f)
        builder.addVertex(1f, -1f, 0f)
        builder.addVertex(1f, 1f, 0f)
        builder.addVertex(-1f, 1f, 0f)
        builder.buildOrThrow().use { RenderSystem.getDevice().createBuffer({ "sniffa tipsy quad" }, GpuBuffer.USAGE_VERTEX, it.vertexBuffer()) }
    }.also { quad = it }

    private fun sway(strength: Float, seconds: Double) {
        val player = Minecraft.getInstance().player ?: return
        val yaw = sin(seconds * SWAY_YAW_SPEED) * SWAY_YAW_DEGREES * strength
        val pitch = sin(seconds * SWAY_PITCH_SPEED + 1.3) * SWAY_PITCH_DEGREES * strength
        player.turn((yaw - swayYaw) * MOUSE_UNITS_PER_DEGREE, (pitch - swayPitch) * MOUSE_UNITS_PER_DEGREE)
        swayYaw = yaw
        swayPitch = pitch
    }

    private fun draw() {
        val now = System.currentTimeMillis()
        val strength = if (Switches.on(Switches.TIPSY_VIEW)) strength(now) else 0f
        if (strength <= 0f) {
            if (swayYaw != 0.0 || swayPitch != 0.0) sway(0f, 0.0)
            return
        }
        val client = Minecraft.getInstance()
        if (client.level == null) return
        val seconds = (now - startedAt) / 1000.0
        sway(strength, seconds)

        val target = client.gameRenderer.mainRenderTarget()
        val source = target.colorTexture ?: return
        val colour = target.colorTextureView ?: return
        val encoder = RenderSystem.getDevice().createCommandEncoder()
        val view = scene.of(source, encoder)
        val values = Matrix4f().zero().m00(seconds.toFloat())
        val transform = RenderSystem.getDynamicUniforms().writeTransform(Matrix4f(), Vector4f(1f, 1f, 1f, strength), Vector3f(), values)
        QuadPass.draw(
            "sniffa tipsy",
            PIPELINE,
            colour,
            null,
            transform,
            quad().slice(),
            6,
            encoder = encoder,
            bind = { pass -> pass.bindTexture("SceneSampler", view, Samplers.linear) },
        )
    }
}
