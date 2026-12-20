package studio.sniffa.hideandseek.client.winter.post.pass

import com.mojang.blaze3d.GpuFormat
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.textures.GpuTexture
import com.mojang.blaze3d.textures.GpuTextureView

class PostTarget(private val label: String) {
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
