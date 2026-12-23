package studio.sniffa.hideandseek.client.cinema.video.playback

import com.mojang.blaze3d.platform.NativeImage
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.client.renderer.texture.DynamicTexture
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.cinema.video.VideoClip
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import javax.imageio.ImageIO
import kotlin.math.min

object VideoFrames {

    private const val BLACK = 0xFF000000.toInt()
    private val TEXTURE: Identifier = HideAndSeek.id("video_frame")

    private class Decoded(val index: Int, val image: NativeImage)

    private val decoder = Executors.newSingleThreadExecutor { Thread(it, "hideandseek-video").apply { isDaemon = true } }

    private val requested = AtomicInteger(-1)
    private val decoding = AtomicInteger(-1)
    private val ready = AtomicReference<Decoded?>(null)
    private var shown = -1
    private var texture: DynamicTexture? = null

    init {
        ImageIO.setUseCache(false)
    }

    fun rewind() {
        shown = -1
        requested.set(-1)
        decoding.set(-1)
    }

    fun clear() {
        ready.getAndSet(null)?.image?.close()
        rewind()
        if (texture != null) {
            texture = null
            Minecraft.getInstance().textureManager.release(TEXTURE)
        }
    }

    fun show(current: VideoClip, index: Int) {
        request(current, index)
        upload()
    }

    fun draw(graphics: GuiGraphicsExtractor, current: VideoClip, width: Int, height: Int, colour: Int) {
        val image = texture ?: return
        if (shown < 0) return
        val scale = min(width.toFloat() / current.width, height.toFloat() / current.height)
        val drawWidth = (current.width * scale).toInt()
        val drawHeight = (current.height * scale).toInt()
        graphics.blit(
            RenderPipelines.GUI_TEXTURED, TEXTURE,
            (width - drawWidth) / 2, (height - drawHeight) / 2, 0f, 0f,
            drawWidth, drawHeight, current.width, current.height, image.pixels.width, image.pixels.height, colour,
        )
    }

    private fun request(current: VideoClip, index: Int) {
        if (requested.getAndSet(index) == index) return
        decoder.execute {
            val target = requested.get()
            if (target < 0 || decoding.get() == target) return@execute
            decoding.set(target)
            val decoded = decode(current, target) ?: return@execute
            ready.getAndSet(Decoded(target, decoded))?.image?.close()
        }
    }

    private fun decode(current: VideoClip, index: Int): NativeImage? {
        val entry = current.zip.getEntry("frames/%06d.jpg".format(index + 1)) ?: return null
        val picture = try {
            current.zip.getInputStream(entry).use { ImageIO.read(it) } ?: return null
        } catch (error: Exception) {
            return null
        }
        val width = picture.width
        val height = picture.height
        val pixels = IntArray(width * height)
        picture.getRGB(0, 0, width, height, pixels, 0, width)
        val image = NativeImage(width, height, false)
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) image.setPixel(x, y, pixels[row + x] or BLACK)
        }
        return image
    }

    private fun upload() {
        val next = ready.getAndSet(null) ?: return
        val current = texture
        if (current == null || current.pixels.width != next.image.width || current.pixels.height != next.image.height) {
            current?.let { Minecraft.getInstance().textureManager.release(TEXTURE) }
            val created = DynamicTexture({ "hideandseek intro video" }, next.image)
            Minecraft.getInstance().textureManager.register(TEXTURE, created)
            texture = created
        } else {
            current.setPixels(next.image)
            current.upload()
        }
        shown = next.index
    }
}
