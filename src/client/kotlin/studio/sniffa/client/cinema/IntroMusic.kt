package studio.sniffa.client.cinema

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.core.Holder
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import kotlin.math.pow

object IntroMusic {

    private const val EIGHTH_TICKS = 3

    private const val G = 13
    private const val A = 15
    private const val B = 17
    private const val D = 20
    private const val LOW_G = 1
    private const val LOW_D = 8

    private val MELODY = listOf(
        B to 2, B to 2, B to 4,
        B to 2, B to 2, B to 4,
        B to 2, D to 2, G to 3, A to 1,
        B to 8,
    )

    private val BASS = listOf(LOW_G to 4, LOW_D to 4, LOW_G to 4, LOW_D to 4, LOW_G to 4, LOW_D to 4, LOW_G to 8)

    private class Note(val tick: Int, val sound: Holder<SoundEvent>, val pitch: Float, val volume: Float)

    private val score: List<Note> = buildList {
        var at = 0
        for ((note, eighths) in MELODY) {
            add(Note(at, SoundEvents.NOTE_BLOCK_BELL, pitchOf(note), 0.9f))
            add(Note(at, SoundEvents.NOTE_BLOCK_HARP, pitchOf(note), 0.35f))
            at += eighths * EIGHTH_TICKS
        }
        val length = at
        at = 0
        for ((note, eighths) in BASS) {
            add(Note(at, SoundEvents.NOTE_BLOCK_BASS, pitchOf(note), 0.7f))
            at += eighths * EIGHTH_TICKS
        }
        var sleigh = 0
        while (sleigh < length) {
            add(Note(sleigh, SoundEvents.NOTE_BLOCK_CHIME, if (sleigh % (EIGHTH_TICKS * 2) == 0) 2f else 1.89f, 0.25f))
            sleigh += EIGHTH_TICKS
        }
    }.sortedBy { it.tick }

    private var playing = -1
    private var next = 0

    fun install() {
        ClientTickEvents.END_CLIENT_TICK.register { tick() }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> playing = -1 }
    }

    fun play() {
        playing = 0
        next = 0
    }

    private fun tick() {
        if (playing < 0) return
        val manager = Minecraft.getInstance().soundManager
        while (next < score.size && score[next].tick <= playing) {
            val note = score[next++]
            manager.play(SimpleSoundInstance.forUI(note.sound.value(), note.pitch, note.volume))
        }
        playing = if (next >= score.size) -1 else playing + 1
    }

    private fun pitchOf(note: Int): Float = 2.0.pow((note - 12) / 12.0).toFloat()
}
