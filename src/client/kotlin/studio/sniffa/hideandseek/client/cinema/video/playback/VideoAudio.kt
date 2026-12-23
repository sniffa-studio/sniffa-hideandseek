package studio.sniffa.hideandseek.client.cinema.video.playback

import net.minecraft.client.Minecraft
import net.minecraft.client.resources.sounds.AbstractSoundInstance
import net.minecraft.client.resources.sounds.SoundInstance
import net.minecraft.client.sounds.AudioStream
import net.minecraft.client.sounds.JOrbisAudioStream
import net.minecraft.resources.Identifier
import net.minecraft.sounds.SoundSource
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.cinema.video.VideoClip
import java.io.ByteArrayInputStream

object VideoAudio {

    private val SOUND: Identifier = HideAndSeek.id("video_intro")

    private var sound: VideoSound? = null
    private var pendingAudio: AudioStream? = null

    fun started(): Boolean = sound != null

    fun take(): AudioStream? = pendingAudio.also { pendingAudio = null }

    fun start(current: VideoClip, elapsed: Long) {
        val bytes = current.audio ?: return
        val instance = VideoSound()
        sound = instance
        pendingAudio = runCatching { SkippingAudioStream(JOrbisAudioStream(ByteArrayInputStream(bytes)), elapsed.coerceAtLeast(0L)) }.getOrNull() ?: return
        Minecraft.getInstance().soundManager.play(instance)
    }

    fun stop() {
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
}
