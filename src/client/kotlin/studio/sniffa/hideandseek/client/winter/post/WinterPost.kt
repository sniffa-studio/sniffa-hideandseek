package studio.sniffa.hideandseek.client.winter.post

import com.mojang.blaze3d.GpuFormat
import com.mojang.blaze3d.systems.CommandEncoder
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.textures.GpuTexture
import com.mojang.blaze3d.textures.GpuTextureView
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.world.attribute.EnvironmentAttributes
import org.joml.Matrix4f
import org.joml.Vector3f
import org.joml.Vector4f
import studio.sniffa.hideandseek.client.net.Handshake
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
            Component.literal("Wenig FPS: Nebel und Leuchten jetzt " + quality.label + " (" + studio.sniffa.hideandseek.client.setup.Keybindings.winterKey().string + ")"),
        )
    }

    private class FrameSize(val width: Int, val height: Int) {
        val halfW = maxOf(1, width / 2)
        val halfH = maxOf(1, height / 2)
        val quarterW = maxOf(1, width / 4)
        val quarterH = maxOf(1, height / 4)
        val eighthW = maxOf(1, width / 8)
        val eighthH = maxOf(1, height / 8)
    }

    private class Views(
        val size: FrameSize,
        val scene: GpuTextureView,
        val bright: GpuTextureView,
        val nearA: GpuTextureView,
        val nearB: GpuTextureView,
        val wideA: GpuTextureView,
        val wideB: GpuTextureView,
        val focusA: GpuTextureView,
        val focusB: GpuTextureView,
    )

    private fun draw(fog: Boolean) {
        if (!Handshake.onEventServer) return
        if (quality == Quality.OFF || !studio.sniffa.hideandseek.client.setup.Switches.on(studio.sniffa.hideandseek.client.setup.Switches.WINTER_LIGHT)) return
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

        val views = size(width, height, source.format)
        val blurred = if (fog) 0f else CinemaFocus.amount()

        val encoder = RenderSystem.getDevice().createCommandEncoder()
        encoder.copyTextureToTexture(source, scene.texture!!, 0, 0, 0, 0, 0, width, height)

        if (!fog) glow(views, blurred)
        composite(views, colour, depth, encoder, fog, night, cameraY, blurred)
    }

    private fun size(width: Int, height: Int, format: GpuFormat): Views {
        val usage = GpuTexture.USAGE_RENDER_ATTACHMENT or GpuTexture.USAGE_TEXTURE_BINDING
        val sceneView = scene.sized(width, height, format, GpuTexture.USAGE_COPY_DST or GpuTexture.USAGE_TEXTURE_BINDING)
        val size = FrameSize(width, height)
        return Views(
            size,
            sceneView,
            bright.sized(size.halfW, size.halfH, GpuFormat.RGBA8_UNORM, usage),
            nearA.sized(size.quarterW, size.quarterH, GpuFormat.RGBA8_UNORM, usage),
            nearB.sized(size.quarterW, size.quarterH, GpuFormat.RGBA8_UNORM, usage),
            wideA.sized(size.eighthW, size.eighthH, GpuFormat.RGBA8_UNORM, usage),
            wideB.sized(size.eighthW, size.eighthH, GpuFormat.RGBA8_UNORM, usage),
            focusA.sized(size.quarterW, size.quarterH, GpuFormat.RGBA8_UNORM, usage),
            focusB.sized(size.quarterW, size.quarterH, GpuFormat.RGBA8_UNORM, usage),
        )
    }

    private fun glow(views: Views, blurred: Float) {
        val size = views.size
        PostPasses.pass(PostPasses.BRIGHT, views.bright, mapOf("SourceSampler" to views.scene), Vector4f(1f / size.width, 1f / size.height, THRESHOLD, KNEE))
        PostPasses.pass(PostPasses.BLUR, views.nearA, mapOf("SourceSampler" to views.bright), Vector4f(1f / size.halfW, 0f, 0f, 0f))
        PostPasses.pass(PostPasses.BLUR, views.nearB, mapOf("SourceSampler" to views.nearA), Vector4f(0f, 1f / size.quarterH, 0f, 0f))
        PostPasses.pass(PostPasses.BLUR, views.wideA, mapOf("SourceSampler" to views.nearB), Vector4f(1f / size.quarterW, 0f, 0f, 0f))
        PostPasses.pass(PostPasses.BLUR, views.wideB, mapOf("SourceSampler" to views.wideA), Vector4f(0f, 1f / size.eighthH, 0f, 0f))
        if (quality == Quality.HIGH) {
            PostPasses.pass(PostPasses.BLUR, views.wideA, mapOf("SourceSampler" to views.wideB), Vector4f(2f / size.eighthW, 0f, 0f, 0f))
            PostPasses.pass(PostPasses.BLUR, views.wideB, mapOf("SourceSampler" to views.wideA), Vector4f(0f, 2f / size.eighthH, 0f, 0f))
        }
        if (blurred > 0f) {
            PostPasses.pass(PostPasses.BLUR, views.focusA, mapOf("SourceSampler" to views.scene), Vector4f(2f / size.width, 0f, 0f, 0f))
            PostPasses.pass(PostPasses.BLUR, views.focusB, mapOf("SourceSampler" to views.focusA), Vector4f(0f, 1f / size.quarterH, 0f, 0f))
            PostPasses.pass(PostPasses.BLUR, views.focusA, mapOf("SourceSampler" to views.focusB), Vector4f(1.5f / size.quarterW, 0f, 0f, 0f))
            PostPasses.pass(PostPasses.BLUR, views.focusB, mapOf("SourceSampler" to views.focusA), Vector4f(0f, 1.5f / size.quarterH, 0f, 0f))
        }
    }

    private fun composite(
        views: Views, colour: GpuTextureView, depth: GpuTextureView, encoder: CommandEncoder,
        fog: Boolean, night: Float, cameraY: Float, blurred: Float,
    ) {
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
                pass.bindTexture("SceneSampler", views.scene, Samplers.nearest)
                pass.bindTexture("DepthSampler", depth, Samplers.nearest)
                pass.bindTexture("NearGlowSampler", views.nearB, Samplers.linear)
                pass.bindTexture("WideGlowSampler", views.wideB, Samplers.linear)
                pass.bindTexture("FocusSampler", views.focusB, Samplers.linear)
            },
        )
    }
}
