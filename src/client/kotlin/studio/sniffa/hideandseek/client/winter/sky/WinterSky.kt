package studio.sniffa.hideandseek.client.winter.sky

import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexFormat
import net.minecraft.client.Camera
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.util.ARGB
import net.minecraft.world.attribute.EnvironmentAttributes
import org.joml.Matrix4f
import org.joml.Vector3f
import org.joml.Vector4f
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.border.BorderZone
import studio.sniffa.hideandseek.client.render.QuadPass
import kotlin.math.PI

object WinterSky {

    private const val ZENITH = 0xFF050B1E.toInt()
    private const val HORIZON = 0xFF18253F.toInt()
    private const val GLOW = 0xFF2B4163.toInt()
    private const val MIDDLE = 0xFF0C1938.toInt()
    private const val CLOUD = 0xFF26304E.toInt()

    private const val CLOUD_THINNING = 0.4f

    private const val NIGHT_GAIN = 2.2f

    private const val MOON_HEIGHT = 100f
    private const val HALO_SIZE = 72f

    private val STARS: RenderPipeline = pipeline("winter_stars", "core/winterstars", DefaultVertexFormat.POSITION_TEX_COLOR, BlendFunction.LIGHTNING, globals = true)
    private val HALO: RenderPipeline = pipeline("moon_halo", "core/moonhalo", DefaultVertexFormat.POSITION_TEX, BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA, globals = false)
    private val HAZE: RenderPipeline = pipeline("sky_haze", "core/skyhaze", DefaultVertexFormat.POSITION_TEX, BlendFunction.TRANSLUCENT, globals = false)

    private var stars: SkyMeshes.Mesh? = null
    private var halo: GpuBuffer? = null
    private var haze: SkyMeshes.Mesh? = null

    @JvmStatic
    var strength = 0f
        private set

    private fun pipeline(name: String, shader: String, format: VertexFormat, blend: BlendFunction, globals: Boolean): RenderPipeline {
        val builder = RenderPipeline.builder()
            .withLocation(HideAndSeek.id("pipeline/$name"))
            .withVertexShader(HideAndSeek.id(shader))
            .withFragmentShader(HideAndSeek.id(shader))
            .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
        if (globals) builder.withBindGroupLayout(BindGroupLayouts.GLOBALS)
        return builder
            .withVertexBinding(0, format)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withColorTargetState(ColorTargetState(blend))
            .withCull(false)
            .build()
    }

    fun install() {
        RenderPipelines.register(STARS)
        RenderPipelines.register(HALO)
        RenderPipelines.register(HAZE)
    }

    private fun night(camera: Camera, partial: Float): Float {
        if (BorderZone.current() == null) return 0f
        val stars = camera.attributeProbe().getValue(EnvironmentAttributes.STAR_BRIGHTNESS, partial)
        return (stars * NIGHT_GAIN).coerceIn(0f, 1f)
    }

    @JvmStatic
    fun extract(camera: Camera, partial: Float, overworld: Boolean, skyColor: Int): Int {
        strength = if (overworld) night(camera, partial) else 0f
        if (strength <= 0f) return skyColor
        return ARGB.srgbLerp(strength, skyColor, ZENITH)
    }

    @JvmStatic
    fun fogColor(camera: Camera, partial: Float, vanilla: Int): Int {
        val night = night(camera, partial)
        if (night <= 0f) return vanilla
        return ARGB.srgbLerp(night, vanilla, HORIZON)
    }

    @JvmStatic
    fun cloudColor(vanilla: Int): Int {
        if (strength <= 0f) return vanilla
        val alpha = ARGB.alpha(vanilla) * (1f - CLOUD_THINNING * strength)
        return ARGB.color(alpha.toInt(), ARGB.srgbLerp(strength, ARGB.opaque(vanilla), CLOUD))
    }

    @JvmStatic
    fun drawStars(poseStack: PoseStack, brightness: Float) {
        val mesh = stars ?: SkyMeshes.stars().also { stars = it }
        val level = (brightness * NIGHT_GAIN).coerceIn(0f, 1f)
        if (level <= 0f) return
        val modelView = RenderSystem.getModelViewStack()
        modelView.pushMatrix()
        modelView.mul(poseStack.last().pose())
        draw(STARS, "sniffa winter stars", mesh.vertices, mesh.indexCount, Matrix4f(modelView), Vector4f(1f, 1f, 1f, level), Matrix4f())
        modelView.popMatrix()
    }

    @JvmStatic
    fun vanillaMoon(brightness: Float): Float = brightness * (1f - strength)

    @JvmStatic
    fun drawMoon(poseStack: PoseStack, moonAngle: Float, rainBrightness: Float) {
        val fade = strength * rainBrightness
        if (fade <= 0f) return
        val buffer = halo ?: SkyMeshes.halo().also { halo = it }
        val modelView = RenderSystem.getModelViewStack()
        modelView.pushMatrix()
        modelView.mul(poseStack.last().pose())
        modelView.rotateY(-PI.toFloat() / 2f)
        modelView.rotateX(moonAngle)
        modelView.translate(0f, MOON_HEIGHT, 0f)
        modelView.scale(HALO_SIZE, 1f, HALO_SIZE)
        draw(HALO, "sniffa moon halo", buffer, 6, Matrix4f(modelView), Vector4f(0.68f, 0.8f, 1f, fade), Matrix4f())
        modelView.popMatrix()
    }

    @JvmStatic
    fun drawHaze() {
        if (strength <= 0f) return
        val mesh = haze ?: SkyMeshes.haze().also { haze = it }
        val colours = Matrix4f().zero()
        colours.m00(ARGB.redFloat(HORIZON)).m01(ARGB.greenFloat(HORIZON)).m02(ARGB.blueFloat(HORIZON))
        colours.m10(ARGB.redFloat(GLOW)).m11(ARGB.greenFloat(GLOW)).m12(ARGB.blueFloat(GLOW))
        colours.m20(ARGB.redFloat(MIDDLE)).m21(ARGB.greenFloat(MIDDLE)).m22(ARGB.blueFloat(MIDDLE))
        draw(HAZE, "sniffa sky haze", mesh.vertices, mesh.indexCount, RenderSystem.getModelViewMatrixCopy(), Vector4f(1f, 1f, 1f, strength), colours)
    }

    private fun draw(pipeline: RenderPipeline, label: String, vertices: GpuBuffer, indexCount: Int, modelView: Matrix4f, modulator: Vector4f, extras: Matrix4f) {
        val target = Minecraft.getInstance().gameRenderer.mainRenderTarget()
        val colour = target.colorTextureView ?: return
        val depth = target.depthTextureView ?: return
        val transform = RenderSystem.getDynamicUniforms().writeTransform(modelView, modulator, Vector3f(), extras)
        QuadPass.draw(
            label,
            pipeline,
            colour,
            depth,
            transform,
            vertices.slice(),
            indexCount,
        )
    }
}
