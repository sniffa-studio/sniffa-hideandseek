package studio.sniffa.client.snow

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.pipeline.BindGroupLayout
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.textures.AddressMode
import com.mojang.blaze3d.textures.FilterMode
import com.mojang.blaze3d.textures.GpuSampler
import com.mojang.blaze3d.textures.GpuTexture
import com.mojang.blaze3d.textures.GpuTextureView
import com.mojang.blaze3d.GpuFormat
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.world.attribute.EnvironmentAttributes
import org.joml.Matrix4f
import org.joml.Vector3f
import org.joml.Vector4f
import studio.sniffa.Hideandseek
import java.util.Optional
import java.util.OptionalDouble

object WinterPost {

    enum class Quality(val label: String) { OFF("aus"), LOW("niedrig"), HIGH("hoch") }

    var quality = Quality.HIGH

    private const val FOG_BASE = -18f
    private const val FOG_DENSITY = 0.0075f
    private const val FOG_FALLOFF = 0.045f
    private const val DAY_FOG = 0.45f
    private const val NIGHT_FOG = 1.0f
    private const val DAY_GLOW = 0.15f
    private const val NIGHT_GLOW = 0.55f
    private const val THRESHOLD = 0.62f
    private const val KNEE = 0.25f

    private fun pipeline(name: String, fragment: String, samplers: List<String>): RenderPipeline {
        val layout = BindGroupLayout.builder()
        samplers.forEach { layout.withSampler(it) }
        return RenderPipeline.builder()
            .withLocation(Hideandseek.id("pipeline/$name"))
            .withVertexShader(Hideandseek.id("core/winterpost"))
            .withFragmentShader(Hideandseek.id("core/$fragment"))
            .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            .withBindGroupLayout(layout.build())
            .withVertexBinding(0, DefaultVertexFormat.POSITION)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withCull(false)
            .build()
    }

    private val BRIGHT = pipeline("winter_bright", "winterbright", listOf("SourceSampler"))
    private val BLUR = pipeline("winter_blur", "winterblur", listOf("SourceSampler"))
    private val COMPOSITE = pipeline(
        "winter_composite", "wintercomposite",
        listOf("SceneSampler", "DepthSampler", "NearGlowSampler", "WideGlowSampler", "FocusSampler"),
    )

    private class Target(val label: String) {
        var texture: GpuTexture? = null
        var view: GpuTextureView? = null

        fun sized(width: Int, height: Int, format: GpuFormat, usage: Int): GpuTextureView {
            val current = texture
            if (current != null && current.getWidth(0) == width && current.getHeight(0) == height && current.format == format) return view!!
            view?.close()
            current?.close()
            val device = RenderSystem.getDevice()
            val fresh = device.createTexture({ label }, usage, format, width, height, 1, 1)
            texture = fresh
            return device.createTextureView(fresh).also { view = it }
        }
    }

    private val scene = Target("sniffa winter scene")
    private val bright = Target("sniffa winter bright")
    private val nearA = Target("sniffa winter near a")
    private val nearB = Target("sniffa winter near b")
    private val wideA = Target("sniffa winter wide a")
    private val wideB = Target("sniffa winter wide b")
    private val focusA = Target("sniffa winter focus a")
    private val focusB = Target("sniffa winter focus b")

    private const val SLOW_FPS = 40.0
    private const val VERY_SLOW_FPS = 26.0
    private const val SLOW_SECONDS = 6.0
    private const val FOCUS_FADE_MILLIS = 700f

    private var lastFrame = 0L
    private var averageFrame = 1.0 / 60.0
    private var slowFor = 0.0
    private var focus = 0f
    private var focusAt = 0L

    private var linear: GpuSampler? = null
    private var nearest: GpuSampler? = null
    private var quad: GpuBuffer? = null

    fun installFog() {
        RenderPipelines.register(BRIGHT)
        RenderPipelines.register(BLUR)
        RenderPipelines.register(COMPOSITE)
        LevelRenderEvents.END_MAIN.register(LevelRenderEvents.EndMain { draw(fog = true) })
    }

    fun installGlow() {
        LevelRenderEvents.END_MAIN.register(LevelRenderEvents.EndMain { draw(fog = false) })
    }

    fun cycle(): Quality {
        quality = Quality.entries[(quality.ordinal + 1) % Quality.entries.size]
        return quality
    }

    private fun quad(): GpuBuffer = quad ?: ByteBufferBuilder(DefaultVertexFormat.POSITION.vertexSize * 4).use { storage ->
        val builder = BufferBuilder(storage, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION)
        builder.addVertex(-1f, -1f, 0f)
        builder.addVertex(1f, -1f, 0f)
        builder.addVertex(1f, 1f, 0f)
        builder.addVertex(-1f, 1f, 0f)
        builder.buildOrThrow().use { RenderSystem.getDevice().createBuffer({ "sniffa winter quad" }, GpuBuffer.USAGE_VERTEX, it.vertexBuffer()) }
    }.also { quad = it }

    private fun linear(): GpuSampler = linear ?: RenderSystem.getDevice().createSampler(
        AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, 1, OptionalDouble.empty(),
    ).also { linear = it }

    private fun nearest(): GpuSampler = nearest ?: RenderSystem.getDevice().createSampler(
        AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.NEAREST, FilterMode.NEAREST, 1, OptionalDouble.empty(),
    ).also { nearest = it }

    private fun watchSpeed() {
        val now = System.nanoTime()
        val last = lastFrame
        lastFrame = now
        if (last == 0L) return
        val seconds = ((now - last) / 1.0e9).coerceIn(0.0, 0.5)
        averageFrame += (seconds - averageFrame) * 0.05
        val fps = 1.0 / averageFrame
        val limit = if (quality == Quality.HIGH) SLOW_FPS else VERY_SLOW_FPS
        slowFor = if (fps < limit) slowFor + seconds else 0.0
        if (slowFor < SLOW_SECONDS) return
        slowFor = 0.0
        quality = if (quality == Quality.HIGH) Quality.LOW else Quality.OFF
        Minecraft.getInstance().player?.sendOverlayMessage(
            net.minecraft.network.chat.Component.literal("Wenig FPS: Nebel und Leuchten jetzt " + quality.label + " (Taste M)"),
        )
    }

    private fun focusAmount(): Float {
        val now = System.currentTimeMillis()
        val elapsed = (now - focusAt).coerceAtLeast(0L).toFloat()
        focusAt = now
        val target = if (studio.sniffa.client.cinema.Cinema.takesOver()) 1f else 0f
        val step = elapsed / FOCUS_FADE_MILLIS
        focus = if (target > focus) minOf(target, focus + step) else maxOf(target, focus - step)
        return focus
    }

    private fun draw(fog: Boolean) {
        if (quality == Quality.OFF) return
        val client = Minecraft.getInstance()
        if (client.level == null) return
        if (!fog) watchSpeed()
        if (quality == Quality.OFF) return
        val target = client.gameRenderer.mainRenderTarget()
        val source = target.colorTexture ?: return
        val colour = target.colorTextureView ?: return
        val depth = target.depthTextureView ?: return
        val width = source.getWidth(0)
        val height = source.getHeight(0)
        if (width < 16 || height < 16) return

        val partial = client.deltaTracker.getGameTimeDeltaPartialTick(false)
        val stars = client.gameRenderer.mainCamera().attributeProbe().getValue(EnvironmentAttributes.STAR_BRIGHTNESS, partial) as Float
        val night = (stars * 2.2f).coerceIn(0f, 1f)
        val cameraY = client.gameRenderer.mainCamera().position().y.toFloat()

        val usage = GpuTexture.USAGE_RENDER_ATTACHMENT or GpuTexture.USAGE_TEXTURE_BINDING
        val sceneView = scene.sized(width, height, source.format, GpuTexture.USAGE_COPY_DST or GpuTexture.USAGE_TEXTURE_BINDING)
        val halfW = maxOf(1, width / 2)
        val halfH = maxOf(1, height / 2)
        val quarterW = maxOf(1, width / 4)
        val quarterH = maxOf(1, height / 4)
        val eighthW = maxOf(1, width / 8)
        val eighthH = maxOf(1, height / 8)
        val brightView = bright.sized(halfW, halfH, GpuFormat.RGBA8_UNORM, usage)
        val nearAView = nearA.sized(quarterW, quarterH, GpuFormat.RGBA8_UNORM, usage)
        val nearBView = nearB.sized(quarterW, quarterH, GpuFormat.RGBA8_UNORM, usage)
        val wideAView = wideA.sized(eighthW, eighthH, GpuFormat.RGBA8_UNORM, usage)
        val wideBView = wideB.sized(eighthW, eighthH, GpuFormat.RGBA8_UNORM, usage)
        val focusAView = focusA.sized(quarterW, quarterH, GpuFormat.RGBA8_UNORM, usage)
        val focusBView = focusB.sized(quarterW, quarterH, GpuFormat.RGBA8_UNORM, usage)
        val blurred = if (fog) 0f else focusAmount()

        val encoder = RenderSystem.getDevice().createCommandEncoder()
        encoder.copyTextureToTexture(source, scene.texture!!, 0, 0, 0, 0, 0, width, height)

        if (!fog) {
            pass(BRIGHT, brightView, mapOf("SourceSampler" to sceneView), Vector4f(1f / width, 1f / height, THRESHOLD, KNEE))
            pass(BLUR, nearAView, mapOf("SourceSampler" to brightView), Vector4f(1f / halfW, 0f, 0f, 0f))
            pass(BLUR, nearBView, mapOf("SourceSampler" to nearAView), Vector4f(0f, 1f / quarterH, 0f, 0f))
            pass(BLUR, wideAView, mapOf("SourceSampler" to nearBView), Vector4f(1f / quarterW, 0f, 0f, 0f))
            pass(BLUR, wideBView, mapOf("SourceSampler" to wideAView), Vector4f(0f, 1f / eighthH, 0f, 0f))
            if (quality == Quality.HIGH) {
                pass(BLUR, wideAView, mapOf("SourceSampler" to wideBView), Vector4f(2f / eighthW, 0f, 0f, 0f))
                pass(BLUR, wideBView, mapOf("SourceSampler" to wideAView), Vector4f(0f, 2f / eighthH, 0f, 0f))
            }
            if (blurred > 0f) {
                pass(BLUR, focusAView, mapOf("SourceSampler" to sceneView), Vector4f(2f / width, 0f, 0f, 0f))
                pass(BLUR, focusBView, mapOf("SourceSampler" to focusAView), Vector4f(0f, 1f / quarterH, 0f, 0f))
                pass(BLUR, focusAView, mapOf("SourceSampler" to focusBView), Vector4f(1.5f / quarterW, 0f, 0f, 0f))
                pass(BLUR, focusBView, mapOf("SourceSampler" to focusAView), Vector4f(0f, 1.5f / quarterH, 0f, 0f))
            }
        }

        val fogStrength = if (fog) DAY_FOG + (NIGHT_FOG - DAY_FOG) * night else 0f
        val glowStrength = if (fog) 0f else DAY_GLOW + (NIGHT_GLOW - DAY_GLOW) * night
        val values = Matrix4f().zero()
            .m00(night).m01(fogStrength).m02(glowStrength).m03(FOG_BASE)
            .m10(FOG_DENSITY).m11(FOG_FALLOFF).m12(if (RenderSystem.getDevice().deviceInfo.isZZeroToOne) 1f else 0f).m13(blurred)
        val transform = RenderSystem.getDynamicUniforms().writeTransform(
            RenderSystem.getModelViewMatrixCopy(), Vector4f(1f, 1f, 1f, 1f), Vector3f(0f, cameraY, 0f), values,
        )
        val indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS)
        encoder.createRenderPass({ "sniffa winter composite" }, colour, Optional.empty()).use { pass ->
            pass.setPipeline(COMPOSITE)
            RenderSystem.bindDefaultUniforms(pass)
            pass.setUniform("DynamicTransforms", transform)
            pass.bindTexture("SceneSampler", sceneView, nearest())
            pass.bindTexture("DepthSampler", depth, nearest())
            pass.bindTexture("NearGlowSampler", nearBView, linear())
            pass.bindTexture("WideGlowSampler", wideBView, linear())
            pass.bindTexture("FocusSampler", focusBView, linear())
            pass.setIndexBuffer(indices.getBuffer(6), indices.type())
            pass.setVertexBuffer(0, quad().slice())
            pass.drawIndexed(6, 1, 0, 0, 0)
        }
    }

    private fun pass(pipeline: RenderPipeline, output: GpuTextureView, inputs: Map<String, GpuTextureView>, parameters: Vector4f) {
        val transform = RenderSystem.getDynamicUniforms().writeTransform(Matrix4f(), parameters, Vector3f(), Matrix4f())
        val indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS)
        RenderSystem.getDevice().createCommandEncoder().createRenderPass({ "sniffa winter pass" }, output, Optional.empty()).use { pass ->
            pass.setPipeline(pipeline)
            RenderSystem.bindDefaultUniforms(pass)
            pass.setUniform("DynamicTransforms", transform)
            inputs.forEach { (name, view) -> pass.bindTexture(name, view, linear()) }
            pass.setIndexBuffer(indices.getBuffer(6), indices.type())
            pass.setVertexBuffer(0, quad().slice())
            pass.drawIndexed(6, 1, 0, 0, 0)
        }
    }
}
