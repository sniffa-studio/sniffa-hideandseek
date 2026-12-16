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
    private const val TICK_MILLIS = 50L
    private const val LOOPS = 1
    private const val DUCK_MILLIS = 1800L
    private const val DUCKED = 0.3f

    private const val G = 13
    private const val A = 15
    private const val B = 17
    private const val C = 18
    private const val D = 20
    private const val LOW_G = 1
    private const val LOW_A = 3
    private const val LOW_C = 6
    private const val LOW_D = 8

    private val BELLS = listOf(B to 2, B to 2, B to 4, B to 2, B to 2, B to 4, B to 2, D to 2, G to 3, A to 1, B to 8)
    private val ANSWER = listOf(C to 2, C to 2, C to 3, C to 1, C to 2, B to 2, B to 2, B to 1, B to 1)
    private val MELODY = BELLS +
        ANSWER + listOf(B to 2, A to 2, A to 2, B to 2, A to 4, D to 4) +
        BELLS +
        ANSWER + listOf(D to 2, D to 2, C to 2, A to 2, G to 8)

    private val BELLS_BASS = listOf(LOW_G to 4, LOW_D to 4, LOW_G to 4, LOW_D to 4, LOW_G to 4, LOW_D to 4, LOW_G to 8)
    private val BASS = BELLS_BASS +
        listOf(LOW_C to 8, LOW_G to 8, LOW_A to 8, LOW_D to 8) +
        BELLS_BASS +
        listOf(LOW_C to 8, LOW_G to 8, LOW_D to 8, LOW_G to 8)

    private val FINALE = listOf(G, B, D)

    private class Note(val tick: Int, val sound: Holder<SoundEvent>, val pitch: Float, val volume: Float)

    private val length: Int = MELODY.sumOf { it.second } * EIGHTH_TICKS

    private val score: List<Note> = buildList {
        var at = 0
        for ((note, eighths) in MELODY) {
            add(Note(at, SoundEvents.NOTE_BLOCK_BELL, pitchOf(note), 0.9f))
            add(Note(at, SoundEvents.NOTE_BLOCK_HARP, pitchOf(note), 0.35f))
            at += eighths * EIGHTH_TICKS
        }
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
    private var landAt = -1
    private var duckFrom = -1

    fun install() {
        ClientTickEvents.END_CLIENT_TICK.register { tick() }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> stop() }
    }

    fun play() {
        playing = 0
        next = 0
        landAt = -1
        duckFrom = -1
    }

    fun land(inMillis: Long) {
        if (playing < 0) return
        landAt = playing + (inMillis / TICK_MILLIS).toInt().coerceAtLeast(0)
        duckFrom = landAt - (DUCK_MILLIS / TICK_MILLIS).toInt()
    }

    private fun stop() {
        playing = -1
        landAt = -1
        duckFrom = -1
    }

    private fun tick() {
        if (playing < 0) return
        val manager = Minecraft.getInstance().soundManager
        if (landAt in 0..playing) {
            for (note in FINALE) {
                manager.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), pitchOf(note), 0.9f))
                manager.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HARP.value(), pitchOf(note), 0.4f))
            }
            manager.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), pitchOf(LOW_G), 0.8f))
            stop()
            return
        }
        val loopTick = playing % length
        if (loopTick == 0) next = 0
        val gain = volume()
        while (next < score.size && score[next].tick <= loopTick) {
            val note = score[next++]
            manager.play(SimpleSoundInstance.forUI(note.sound.value(), note.pitch, note.volume * gain))
        }
        playing++
        if (landAt < 0 && playing >= length * LOOPS) stop()
    }

    private fun volume(): Float {
        if (duckFrom < 0 || playing < duckFrom) return 1f
        val share = (playing - duckFrom).toFloat() / (landAt - duckFrom).coerceAtLeast(1)
        return 1f - (1f - DUCKED) * share.coerceIn(0f, 1f)
    }

    private fun pitchOf(note: Int): Float = 2.0.pow((note - 12) / 12.0).toFloat()
}
