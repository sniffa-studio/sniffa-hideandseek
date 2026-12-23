package studio.sniffa.hideandseek.client.cinema.video.playback

import net.minecraft.client.sounds.AudioStream
import java.nio.ByteBuffer
import javax.sound.sampled.AudioFormat
import kotlin.math.min

class SkippingAudioStream(private val inner: AudioStream, offsetMillis: Long) : AudioStream {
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
