package studio.sniffa.hideandseek.client.cinema

import com.google.gson.JsonParser
import com.mojang.blaze3d.platform.NativeImage
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.client.renderer.texture.DynamicTexture
import net.minecraft.client.resources.sounds.AbstractSoundInstance
import net.minecraft.client.resources.sounds.SoundInstance
import net.minecraft.client.sounds.AudioStream
import net.minecraft.client.sounds.JOrbisAudioStream
import net.minecraft.resources.Identifier
import net.minecraft.sounds.SoundSource
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.net.payload.cinema.VideoPayload
import java.io.ByteArrayInputStream
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.time.Duration
import java.util.HexFormat
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import java.util.zip.ZipFile
import javax.imageio.ImageIO
import javax.sound.sampled.AudioFormat
import kotlin.math.min
import org.slf4j.LoggerFactory

object VideoIntro {

    val SOUND: Identifier = HideAndSeek.id("video_intro")
    @JvmField
    val STREAM: Identifier = HideAndSeek.id("sounds/video_intro.ogg")

    private const val FADE_IN_MILLIS = 400f
    private const val FADE_OUT_MILLIS = 700f
    private const val END_GRACE_MILLIS = 200L
    private const val BLACK = 0xFF000000.toInt()
    private const val LOADING = "Intro wird geladen"
    private const val TEXT = 0xFFE6EBE7.toInt()
    private const val QUIET = 0xFF97A199.toInt()
    private const val BAR_WIDTH = 160
    private const val BAR_GREEN = 0xFF46C06E.toInt()
    private const val BAR_BACK = 0xFF2A302B.toInt()

    private val TEXTURE: Identifier = HideAndSeek.id("video_frame")
    private val LOGGER = LoggerFactory.getLogger("hideandseek-video")

    private class Clip(
        val sha: String,
        val zip: ZipFile,
        val fps: Int,
        val frames: Int,
        val width: Int,
        val height: Int,
        val lengthMillis: Int,
        val audio: ByteArray?,
    )

    private class Showing(val startedAt: Long, val lengthMillis: Int)

    private class Decoded(val index: Int, val image: NativeImage)

    private val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build()
    private val decoder = Executors.newSingleThreadExecutor { Thread(it, "hideandseek-video").apply { isDaemon = true } }
    private val loader = Executors.newSingleThreadExecutor { Thread(it, "hideandseek-video-download").apply { isDaemon = true } }

    @Volatile
    private var wanted: VideoPayload? = null

    @Volatile
    private var clip: Clip? = null

    @Volatile
    private var progress = 0f

    @Volatile
    private var showing: Showing? = null

    private val requested = AtomicInteger(-1)
    private val decoding = AtomicInteger(-1)
    private val ready = AtomicReference<Decoded?>(null)
    private var shown = -1
    private var texture: DynamicTexture? = null
    private var sound: VideoSound? = null
    private var pendingAudio: AudioStream? = null

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(VideoPayload.TYPE) { payload, _ ->
            when (payload.kind) {
                VideoPayload.ANNOUNCE -> announce(payload)
                VideoPayload.PLAY -> play(payload)
                VideoPayload.STOP -> stop()
            }
        }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> stop() }
    }

    @JvmStatic
    fun covers(): Boolean = showing != null

    @JvmStatic
    fun takeAudio(): AudioStream? = pendingAudio.also { pendingAudio = null }

    private fun announce(payload: VideoPayload) {
        if (payload.sha256.isEmpty()) return
        if (wanted?.sha256 == payload.sha256) return
        wanted = payload
        if (clip?.sha == payload.sha256) return
        progress = 0f
        loader.execute { fetch(payload) }
    }

    private fun play(payload: VideoPayload) {
        if (payload.sha256.isNotEmpty()) announce(payload)
        stopSound()
        shown = -1
        requested.set(-1)
        decoding.set(-1)
        showing = Showing(System.currentTimeMillis() - payload.offsetMillis, payload.lengthMillis)
    }

    private fun stop() {
        showing = null
        stopSound()
        ready.getAndSet(null)?.image?.close()
        shown = -1
        requested.set(-1)
        decoding.set(-1)
    }

    private fun cacheDir(): Path = FabricLoader.getInstance().gameDir.resolve("hideandseek").resolve("video")

    private fun fetch(payload: VideoPayload) {
        try {
            val dir = cacheDir()
            Files.createDirectories(dir)
            val target = dir.resolve(payload.sha256 + ".zip")
            if (!Files.exists(target) || sha256(target) != payload.sha256) {
                val part = dir.resolve(payload.sha256 + ".part")
                val request = HttpRequest.newBuilder(URI.create(payload.url)).timeout(Duration.ofMinutes(5)).GET().build()
                val response = http.send(request, HttpResponse.BodyHandlers.ofInputStream())
                if (response.statusCode() != 200) return
                val total = response.headers().firstValueAsLong("content-length").orElse(payload.sizeKb * 1024L).coerceAtLeast(1L)
                response.body().use { input ->
                    Files.newOutputStream(part).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var done = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            done += read
                            progress = (done.toFloat() / total).coerceAtMost(0.99f)
                            if (wanted?.sha256 != payload.sha256) return
                        }
                    }
                }
                if (sha256(part) != payload.sha256) {
                    Files.deleteIfExists(part)
                    return
                }
                Files.move(part, target, StandardCopyOption.REPLACE_EXISTING)
            }
            val opened = open(payload.sha256, target)
            if (wanted?.sha256 != payload.sha256) {
                opened.zip.close()
                return
            }
            val old = clip
            clip = opened
            progress = 1f
            old?.zip?.close()
            Files.list(dir).use { files ->
                files.filter { it != target && it.fileName.toString().endsWith(".zip") }.forEach { Files.deleteIfExists(it) }
            }
        } catch (error: Exception) {
            LOGGER.warn("Could not load the intro video", error)
        }
    }

    private fun open(sha: String, file: Path): Clip {
        val zip = ZipFile(file.toFile())
        val manifest = zip.getInputStream(zip.getEntry("manifest.json")).use { JsonParser.parseString(String(it.readAllBytes())).asJsonObject }
        val audio = zip.getEntry("audio.ogg")?.let { entry -> zip.getInputStream(entry).use { it.readAllBytes() } }
        return Clip(
            sha,
            zip,
            manifest.get("fps").asInt,
            manifest.get("frames").asInt,
            manifest.get("width").asInt,
            manifest.get("height").asInt,
            manifest.get("lengthMillis").asInt,
            audio,
        )
    }

    private fun sha256(file: Path): String {
        val digest = MessageDigest.getInstance("SHA-256")
        Files.newInputStream(file).use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return HexFormat.of().formatHex(digest.digest())
    }

    @JvmStatic
    fun draw(graphics: GuiGraphicsExtractor) {
        val now = System.currentTimeMillis()
        val playing = showing ?: return
        val width = graphics.guiWidth()
        val height = graphics.guiHeight()
        graphics.fill(0, 0, width, height, BLACK)
        val elapsed = now - playing.startedAt
        if (elapsed > playing.lengthMillis + END_GRACE_MILLIS) {
            stop()
            return
        }
        val current = clip
        if (current == null || current.sha != wanted?.sha256) {
            loading(graphics, width, height)
            return
        }
        if (sound == null && current.audio != null && elapsed < current.lengthMillis - 500) startSound(current, elapsed)
        val index = (elapsed * current.fps / 1000L).toInt().coerceIn(0, current.frames - 1)
        request(current, index)
        upload()
        val image = texture ?: return
        if (shown < 0) return
        val scale = min(width.toFloat() / current.width, height.toFloat() / current.height)
        val drawWidth = (current.width * scale).toInt()
        val drawHeight = (current.height * scale).toInt()
        val fadeIn = (elapsed / FADE_IN_MILLIS).coerceIn(0f, 1f)
        val fadeOut = ((playing.lengthMillis - elapsed) / FADE_OUT_MILLIS).coerceIn(0f, 1f)
        val alpha = (min(fadeIn, fadeOut) * 255f).toInt().coerceIn(0, 255)
        val colour = (alpha shl 24) or 0xFFFFFF
        graphics.blit(
            RenderPipelines.GUI_TEXTURED, TEXTURE,
            (width - drawWidth) / 2, (height - drawHeight) / 2, 0f, 0f,
            drawWidth, drawHeight, current.width, current.height, image.pixels.width, image.pixels.height, colour,
        )
    }

    private fun loading(graphics: GuiGraphicsExtractor, width: Int, height: Int) {
        val font = Minecraft.getInstance().font
        val percent = "${(progress * 100f).toInt()} %"
        graphics.text(font, LOADING, (width - font.width(LOADING)) / 2, height / 2 - 14, TEXT, false)
        val left = (width - BAR_WIDTH) / 2
        graphics.fill(left, height / 2, left + BAR_WIDTH, height / 2 + 3, BAR_BACK)
        graphics.fill(left, height / 2, left + (BAR_WIDTH * progress).toInt(), height / 2 + 3, BAR_GREEN)
        graphics.text(font, percent, (width - font.width(percent)) / 2, height / 2 + 8, QUIET, false)
    }

    private fun request(current: Clip, index: Int) {
        if (requested.getAndSet(index) == index) return
        decoder.execute {
            val target = requested.get()
            if (target < 0 || decoding.get() == target) return@execute
            decoding.set(target)
            val decoded = decode(current, target) ?: return@execute
            ready.getAndSet(Decoded(target, decoded))?.image?.close()
        }
    }

    private fun decode(current: Clip, index: Int): NativeImage? {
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

    private fun startSound(current: Clip, elapsed: Long) {
        val bytes = current.audio ?: return
        pendingAudio = Skipping(JOrbisAudioStream(ByteArrayInputStream(bytes)), elapsed.coerceAtLeast(0L))
        val instance = VideoSound()
        sound = instance
        Minecraft.getInstance().soundManager.play(instance)
    }

    private fun stopSound() {
        sound?.let { Minecraft.getInstance().soundManager.stop(it) }
        sound = null
        pendingAudio?.close()
        pendingAudio = null
    }

    private class VideoSound : AbstractSoundInstance(SOUND, SoundSource.MASTER, SoundInstance.createUnseededRandom()) {
        init {
            relative = true
            attenuation = SoundInstance.Attenuation.NONE
        }
    }

    private class Skipping(private val inner: AudioStream, offsetMillis: Long) : AudioStream {
        private var skip: Long

        init {
            val format = inner.format
            val frameBytes = format.frameSize.coerceAtLeast(1)
            skip = (offsetMillis * format.frameRate / 1000f).toLong() * frameBytes
        }

        override fun getFormat(): AudioFormat = inner.format

        override fun read(size: Int): ByteBuffer {
            while (skip > 0) {
                val chunk = inner.read(min(skip, 1L shl 16).toInt())
                if (!chunk.hasRemaining()) return chunk
                if (chunk.remaining() > skip) {
                    chunk.position(chunk.position() + skip.toInt())
                    skip = 0
                    return chunk
                }
                skip -= chunk.remaining()
            }
            return inner.read(size)
        }

        override fun close() = inner.close()
    }
}
