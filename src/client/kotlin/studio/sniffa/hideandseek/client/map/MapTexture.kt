package studio.sniffa.hideandseek.client.map

import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.textures.AddressMode
import com.mojang.blaze3d.textures.FilterMode
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.texture.DynamicTexture
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.map.paint.BlockRelief
import studio.sniffa.hideandseek.client.map.paint.MapPaint

object MapTexture {

    private const val LEVELS = 4

    @Volatile
    private var builtFor = 0
    private var levels: List<Identifier> = emptyList()

    private var prepared: Pair<Int, List<NativeImage>>? = null

    fun painted(map: MapState.ReadyMap): Boolean = builtFor == map.meta.hash

    fun prepare(map: MapState.ReadyMap) = synchronized(this) {
        if (builtFor == map.meta.hash || prepared?.first == map.meta.hash) return
        discard()
        prepared = map.meta.hash to paint(map)
    }

    fun of(map: MapState.ReadyMap, blocksPerPixel: Double): Identifier {
        if (levels.isEmpty() || builtFor != map.meta.hash) upload(map)
        val texels = blocksPerPixel * if (map.ground != null) BlockRelief.SCALE else 1
        return levels[
            when {
                texels > 6.0 -> 3
                texels > 3.0 -> 2
                texels > 1.5 -> 1
                else -> 0
            }
        ]
    }

    fun forget() = synchronized(this) {
        discard()
        builtFor = 0
        levels.forEach(Minecraft.getInstance().textureManager::release)
        levels = emptyList()
    }

    private fun discard() {
        prepared?.second?.forEach(NativeImage::close)
        prepared = null
    }

    private fun paint(map: MapState.ReadyMap): List<NativeImage> {
        val paint = MapPaint(map)
        val ground = map.ground
        var pixels = if (ground != null) BlockRelief(ground, paint).build() else paint.paint()
        var size = map.meta.size * if (ground != null) BlockRelief.SCALE else 1
        return List(LEVELS) { level ->
            if (level > 0) {
                pixels = halved(pixels, size)
                size /= 2
            }
            imageOf(pixels, size)
        }
    }

    private fun upload(map: MapState.ReadyMap) = synchronized(this) {
        val manager = Minecraft.getInstance().textureManager
        levels.forEach(manager::release)

        val images = prepared?.takeIf { it.first == map.meta.hash }?.second ?: paint(map)
        prepared = null
        levels = images.mapIndexed { level, image ->
            HideAndSeek.id("map/" + Integer.toUnsignedString(map.meta.hash, 16) + "_$level")
                .also { manager.register(it, SmoothTexture(image)) }
        }
        builtFor = map.meta.hash
    }

    private fun imageOf(pixels: IntArray, size: Int): NativeImage {
        val image = NativeImage(size, size, false)
        for (z in 0 until size) for (x in 0 until size) image.setPixel(x, z, pixels[z * size + x])
        return image
    }

    private fun halved(pixels: IntArray, size: Int): IntArray {
        val half = size / 2
        val result = IntArray(half * half)
        for (at in result.indices) {
            val from = (at / half * 2) * size + at % half * 2
            result[at] = mean(pixels[from], pixels[from + 1], pixels[from + size], pixels[from + size + 1])
        }
        return result
    }

    private fun mean(a: Int, b: Int, c: Int, d: Int): Int {
        val alphas = (a ushr 24) + (b ushr 24) + (c ushr 24) + (d ushr 24)
        if (alphas == 0) return 0
        fun part(shift: Int): Int {
            fun weighed(argb: Int) = (argb shr shift and 0xFF) * (argb ushr 24)
            return (weighed(a) + weighed(b) + weighed(c) + weighed(d)) / alphas shl shift
        }
        return (alphas / 4 shl 24) or part(16) or part(8) or part(0)
    }

    private class SmoothTexture(image: NativeImage) : DynamicTexture({ "sniffa map" }, image) {
        init {
            sampler = RenderSystem.getSamplerCache().getSampler(
                AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE,
                FilterMode.LINEAR, FilterMode.NEAREST, false,
            )
        }
    }
}
