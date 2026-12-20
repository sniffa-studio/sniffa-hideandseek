package studio.sniffa.hideandseek.client.winter.post

import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.textures.GpuTexture
import com.mojang.blaze3d.GpuFormat
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.world.attribute.EnvironmentAttributes
import org.joml.Matrix4f
import org.joml.Vector3f
import org.joml.Vector4f
import studio.sniffa.hideandseek.client.render.QuadPass
import studio.sniffa.hideandseek.client.render.Samplers
import studio.sniffa.hideandseek.client.winter.post.pass.PostPasses
import studio.sniffa.hideandseek.client.winter.post.pass.PostTarget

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

    private val scene = PostTarget("sniffa winter scene")
    private val bright = PostTarget("sniffa winter bright")
    private val nearA = PostTarget("sniffa winter near a")
    private val nearB = PostTarget("sniffa winter near b")
    private val wideA = PostTarget("sniffa winter wide a")
    private val wideB = PostTarget("sniffa winter wide b")
    private val focusA = PostTarget("sniffa winter focus a")
    private val focusB = PostTarget("sniffa winter focus b")

    fun installFog() {
        PostPasses.register()
        LevelRenderEvents.END_MAIN.register(LevelRenderEvents.EndMain { draw(fog = true) })
    }

    fun installGlow() {
        LevelRenderEvents.END_MAIN.register(LevelRenderEvents.EndMain { draw(fog = false) })
    }

    fun cycle(): Quality {
        quality = Quality.entries[(quality.ordinal + 1) % Quality.entries.size]
        return quality
    }

    private fun watchSpeed() {
        if (!FrameRateWatch.tooSlow(quality)) return
        quality = if (quality == Quality.HIGH) Quality.LOW else Quality.OFF
        Minecraft.getInstance().player?.sendOverlayMessage(
            Component.literal("Wenig FPS: Nebel und Leuchten jetzt " + quality.label + " (Taste M)"),
        )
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
        val stars = client.gameRenderer.mainCamera().attributeProbe().getValue(EnvironmentAttributes.STAR_BRIGHTNESS, partial)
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
        val blurred = if (fog) 0f else CinemaFocus.amount()

        val encoder = RenderSystem.getDevice().createCommandEncoder()
        encoder.copyTextureToTexture(source, scene.texture!!, 0, 0, 0, 0, 0, width, height)

        if (!fog) {
            PostPasses.pass(PostPasses.BRIGHT, brightView, mapOf("SourceSampler" to sceneView), Vector4f(1f / width, 1f / height, THRESHOLD, KNEE))
            PostPasses.pass(PostPasses.BLUR, nearAView, mapOf("SourceSampler" to brightView), Vector4f(1f / halfW, 0f, 0f, 0f))
            PostPasses.pass(PostPasses.BLUR, nearBView, mapOf("SourceSampler" to nearAView), Vector4f(0f, 1f / quarterH, 0f, 0f))
            PostPasses.pass(PostPasses.BLUR, wideAView, mapOf("SourceSampler" to nearBView), Vector4f(1f / quarterW, 0f, 0f, 0f))
            PostPasses.pass(PostPasses.BLUR, wideBView, mapOf("SourceSampler" to wideAView), Vector4f(0f, 1f / eighthH, 0f, 0f))
            if (quality == Quality.HIGH) {
                PostPasses.pass(PostPasses.BLUR, wideAView, mapOf("SourceSampler" to wideBView), Vector4f(2f / eighthW, 0f, 0f, 0f))
                PostPasses.pass(PostPasses.BLUR, wideBView, mapOf("SourceSampler" to wideAView), Vector4f(0f, 2f / eighthH, 0f, 0f))
            }
            if (blurred > 0f) {
                PostPasses.pass(PostPasses.BLUR, focusAView, mapOf("SourceSampler" to sceneView), Vector4f(2f / width, 0f, 0f, 0f))
                PostPasses.pass(PostPasses.BLUR, focusBView, mapOf("SourceSampler" to focusAView), Vector4f(0f, 1f / quarterH, 0f, 0f))
                PostPasses.pass(PostPasses.BLUR, focusAView, mapOf("SourceSampler" to focusBView), Vector4f(1.5f / quarterW, 0f, 0f, 0f))
                PostPasses.pass(PostPasses.BLUR, focusBView, mapOf("SourceSampler" to focusAView), Vector4f(0f, 1.5f / quarterH, 0f, 0f))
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
        QuadPass.draw(
            "sniffa winter composite",
            PostPasses.COMPOSITE,
            colour,
            null,
            transform,
            PostPasses.quad().slice(),
            6,
            encoder = encoder,
            bind = { pass ->
                pass.bindTexture("SceneSampler", sceneView, Samplers.nearest)
                pass.bindTexture("DepthSampler", depth, Samplers.nearest)
                pass.bindTexture("NearGlowSampler", nearBView, Samplers.linear)
                pass.bindTexture("WideGlowSampler", wideBView, Samplers.linear)
                pass.bindTexture("FocusSampler", focusBView, Samplers.linear)
            },
        )
    }
}
