package studio.sniffa.hideandseek.client.cinema

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.core.Holder
import net.minecraft.resources.Identifier
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import kotlin.math.pow

object IntroMusic {

    private const val EIGHTH_TICKS = 3
    private const val TICK_MILLIS = 50L
    private const val DUCK_TICKS = 36
    private const val RETURN_TICKS = 14
    private const val DUCKED = 0.3f
    private const val RISER_TICKS = 12
    private const val THUNDER_QUIET_MILLIS = 4000L
    private const val OUTRO_TICKS = 24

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

    private val CHORD = listOf(G, B, D)
    private val SPARKLE = listOf(LOW_D, G, B, D)

    private class Note(val tick: Int, val sound: Holder<SoundEvent>, val pitch: Float, val volume: Float)

    private class Hit(val tick: Int, val sound: SoundEvent, val pitch: Float, val volume: Float)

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

    private val accent: List<Hit> by lazy {
        buildList {
            add(Hit(-RISER_TICKS, SoundEvents.TRIDENT_RIPTIDE_3.value(), 1.15f, 0.5f))
            add(Hit(0, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8f, 0.8f))
            add(Hit(0, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.5f, 1f))
            add(Hit(0, SoundEvents.BELL_BLOCK, 1f, 0.9f))
            add(Hit(0, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, 0.6f))
            add(Hit(0, SoundEvents.NOTE_BLOCK_BASS.value(), pitchOf(LOW_G), 0.8f))
            for (note in CHORD) {
                add(Hit(0, SoundEvents.NOTE_BLOCK_BELL.value(), pitchOf(note), 0.8f))
                add(Hit(0, SoundEvents.NOTE_BLOCK_HARP.value(), pitchOf(note), 0.4f))
            }
            SPARKLE.forEachIndexed { index, note -> add(Hit(2 + index * 2, SoundEvents.NOTE_BLOCK_CHIME.value(), pitchOf(note), 0.45f)) }
            add(Hit(6, SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.1f, 0.5f))
            add(Hit(10, SoundEvents.BELL_RESONATE, 1f, 0.4f))
        }.sortedBy { it.tick }
    }

    private val thunder: Set<Identifier> by lazy {
        setOf(SoundEvents.LIGHTNING_BOLT_THUNDER.location(), SoundEvents.LIGHTNING_BOLT_IMPACT.location())
    }

    private var clock = 0
    private var playing = -1
    private var next = 0
    private var landing = -1
    private var ending = -1
    private var nextHit = Int.MAX_VALUE
    private var quietUntil = 0L
    private var ownImpact = false

    fun install() {
        ClientTickEvents.END_CLIENT_TICK.register { tick() }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client -> client.execute { stop() } }
    }

    fun play() {
        playing = 0
        next = 0
        landing = -1
        ending = -1
        nextHit = Int.MAX_VALUE
    }

    fun land(inMillis: Long, endsInMillis: Long) {
        landing = clock + (inMillis / TICK_MILLIS).toInt().coerceAtLeast(RISER_TICKS)
        ending = clock + (endsInMillis / TICK_MILLIS).toInt()
        nextHit = 0
        quietUntil = System.currentTimeMillis() + inMillis + THUNDER_QUIET_MILLIS
    }

    @JvmStatic
    fun silences(sound: Identifier): Boolean = !ownImpact && System.currentTimeMillis() < quietUntil && sound in thunder

    private fun stop() {
        playing = -1
        landing = -1
        ending = -1
        nextHit = Int.MAX_VALUE
        quietUntil = 0L
    }

    private fun tick() {
        val manager = Minecraft.getInstance().soundManager
        while (nextHit < accent.size && landing + accent[nextHit].tick <= clock) {
            val hit = accent[nextHit++]
            ownImpact = true
            manager.play(SimpleSoundInstance.forUI(hit.sound, hit.pitch, hit.volume))
            ownImpact = false
        }
        if (playing >= 0) {
            val gain = volume()
            while (next < score.size && score[next].tick <= playing) {
                val note = score[next++]
                manager.play(SimpleSoundInstance.forUI(note.sound.value(), note.pitch, note.volume * gain))
            }
            playing = if (playing + 1 >= length || (ending >= 0 && clock >= ending)) -1 else playing + 1
        }
        clock++
    }

    private fun volume(): Float = duck() * outro()

    private fun outro(): Float {
        if (ending < 0) return 1f
        return ((ending - clock).toFloat() / OUTRO_TICKS).coerceIn(0f, 1f)
    }

    private fun duck(): Float {
        if (landing < 0) return 1f
        val toLanding = landing - clock
        if (toLanding > DUCK_TICKS) return 1f
        if (toLanding >= 0) return 1f - (1f - DUCKED) * (1f - toLanding.toFloat() / DUCK_TICKS)
        return DUCKED + (1f - DUCKED) * ((-toLanding).toFloat() / RETURN_TICKS).coerceAtMost(1f)
    }

    private fun pitchOf(note: Int): Float = 2.0.pow((note - 12) / 12.0).toFloat()
}
