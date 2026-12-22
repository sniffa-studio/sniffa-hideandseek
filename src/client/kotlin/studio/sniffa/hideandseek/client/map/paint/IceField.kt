package studio.sniffa.hideandseek.client.map.paint

import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.textures.AddressMode
import com.mojang.blaze3d.textures.FilterMode
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.client.renderer.texture.DynamicTexture
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.map.screen.MapView
import kotlin.math.ceil
import kotlin.math.floor

object IceField {

    private val SOURCE = Identifier.withDefaultNamespace("textures/block/packed_ice.png")
    private val FIELD = HideAndSeek.id("map/ice")

    private const val TILE_BLOCKS = 48.0
    private const val CONTRAST = 0.6f
    private const val DEPTH = 0.88f

    private var side = 0

    fun load() {
        val resource = Minecraft.getInstance().resourceManager.getResource(SOURCE).orElseThrow()
        val image = resource.open().use(NativeImage::read)
        calm(image)
        side = image.width
        Minecraft.getInstance().textureManager.register(FIELD, Tiled(image))
    }

    fun draw(graphics: GuiGraphicsExtractor, view: MapView, width: Int, height: Int) {
        val firstX = floor(view.toWorldX(0.0) / TILE_BLOCKS)
        val firstZ = floor(view.toWorldZ(0.0) / TILE_BLOCKS)
        val tile = TILE_BLOCKS * view.scale
        val across = (ceil(width / tile).toInt() + 1) * side
        val down = (ceil(height / tile).toInt() + 1) * side

        graphics.pose().pushMatrix()
        graphics.pose().translate(
            view.toScreenX(firstX * TILE_BLOCKS).toFloat(),
            view.toScreenZ(firstZ * TILE_BLOCKS).toFloat(),
        )
        graphics.pose().scale((tile / side).toFloat(), (tile / side).toFloat())
        graphics.blit(RenderPipelines.GUI_TEXTURED, FIELD, 0, 0, 0f, 0f, across, down, across, down, side, side)
        graphics.pose().popMatrix()
    }

    private fun calm(image: NativeImage) {
        val count = image.width * image.height
        val mean = IntArray(3)
        eachPixel(image) { x, y -> SHIFTS.forEachIndexed { at, shift -> mean[at] += image.getPixel(x, y) shr shift and 0xFF } }
        eachPixel(image) { x, y ->
            val argb = image.getPixel(x, y)
            var result = 0xFF shl 24
            SHIFTS.forEachIndexed { at, shift ->
                val middle = mean[at] / count
                val part = middle + ((argb shr shift and 0xFF) - middle) * CONTRAST
                result = result or ((part * DEPTH).toInt().coerceIn(0, 255) shl shift)
            }
            image.setPixel(x, y, result)
        }
    }

    private inline fun eachPixel(image: NativeImage, visit: (Int, Int) -> Unit) {
        for (y in 0 until image.height) for (x in 0 until image.width) visit(x, y)
    }

    private val SHIFTS = intArrayOf(16, 8, 0)

    private class Tiled(image: NativeImage) : DynamicTexture({ "sniffa map ice" }, image) {
        init {
            sampler = RenderSystem.getSamplerCache().getSampler(
                AddressMode.REPEAT, AddressMode.REPEAT, FilterMode.LINEAR, FilterMode.NEAREST, false,
            )
        }
    }
}
