package studio.sniffa.hideandseek.client.cinema

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.sounds.AudioStream
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.cinema.video.VideoAudio
import studio.sniffa.hideandseek.client.cinema.video.VideoDownload
import studio.sniffa.hideandseek.client.cinema.video.VideoFrames
import studio.sniffa.hideandseek.net.payload.cinema.VideoPayload
import kotlin.math.min

object VideoIntro {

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

    private class Showing(val startedAt: Long, val lengthMillis: Int)

    @Volatile
    private var showing: Showing? = null

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(VideoPayload.TYPE) { payload, _ ->
            when (payload.kind) {
                VideoPayload.ANNOUNCE -> VideoDownload.announce(payload)
                VideoPayload.PLAY -> play(payload)
                VideoPayload.STOP -> stop()
            }
        }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> stop() }
    }

    @JvmStatic
    fun covers(): Boolean = showing != null

    @JvmStatic
    fun takeAudio(): AudioStream? = VideoAudio.take()

    private fun play(payload: VideoPayload) {
        if (payload.sha256.isNotEmpty()) VideoDownload.announce(payload)
        VideoAudio.stop()
        VideoFrames.rewind()
        showing = Showing(System.currentTimeMillis() - payload.offsetMillis, payload.lengthMillis)
    }

    private fun stop() {
        showing = null
        VideoAudio.stop()
        VideoFrames.clear()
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
        val current = VideoDownload.clip
        if (current == null || current.sha != VideoDownload.wanted?.sha256) {
            loading(graphics, width, height)
            return
        }
        if (!VideoAudio.started() && current.audio != null && elapsed < current.lengthMillis - 500) VideoAudio.start(current, elapsed)
        val index = (elapsed * current.fps / 1000L).toInt().coerceIn(0, current.frames - 1)
        VideoFrames.show(current, index)
        val fadeIn = (elapsed / FADE_IN_MILLIS).coerceIn(0f, 1f)
        val fadeOut = ((playing.lengthMillis - elapsed) / FADE_OUT_MILLIS).coerceIn(0f, 1f)
        val alpha = (min(fadeIn, fadeOut) * 255f).toInt().coerceIn(0, 255)
        val colour = (alpha shl 24) or 0xFFFFFF
        VideoFrames.draw(graphics, current, width, height, colour)
    }

    private fun loading(graphics: GuiGraphicsExtractor, width: Int, height: Int) {
        val font = Minecraft.getInstance().font
        val percent = "${(VideoDownload.progress * 100f).toInt()} %"
        graphics.text(font, LOADING, (width - font.width(LOADING)) / 2, height / 2 - 14, TEXT, false)
        val left = (width - BAR_WIDTH) / 2
        graphics.fill(left, height / 2, left + BAR_WIDTH, height / 2 + 3, BAR_BACK)
        graphics.fill(left, height / 2, left + (BAR_WIDTH * VideoDownload.progress).toInt(), height / 2 + 3, BAR_GREEN)
        graphics.text(font, percent, (width - font.width(percent)) / 2, height / 2 + 8, QUIET, false)
    }
}
