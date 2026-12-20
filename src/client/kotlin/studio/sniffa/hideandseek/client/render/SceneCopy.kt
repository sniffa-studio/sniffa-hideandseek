package studio.sniffa.hideandseek.client.render

import com.mojang.blaze3d.systems.CommandEncoder
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.textures.GpuTexture
import com.mojang.blaze3d.textures.GpuTextureView

class SceneCopy(private val label: String) {

    private var copy: GpuTexture? = null

    private var view: GpuTextureView? = null

    fun of(source: GpuTexture, encoder: CommandEncoder): GpuTextureView {
        val target = sizedLike(source)
        encoder.copyTextureToTexture(source, copy!!, 0, 0, 0, 0, 0, source.getWidth(0), source.getHeight(0))
        return target
    }

    private fun sizedLike(source: GpuTexture): GpuTextureView {
        val current = copy
        if (current != null && current.getWidth(0) == source.getWidth(0) && current.getHeight(0) == source.getHeight(0) && current.format == source.format) {
            return view!!
        }
        view?.close()
        current?.close()
        val device = RenderSystem.getDevice()
        val fresh = device.createTexture({ label }, GpuTexture.USAGE_COPY_DST or GpuTexture.USAGE_TEXTURE_BINDING, source.format, source.getWidth(0), source.getHeight(0), 1, 1)
        copy = fresh
        return device.createTextureView(fresh).also { view = it }
    }
}
