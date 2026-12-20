package studio.sniffa.hideandseek.client.cinema.scene.score

import net.minecraft.client.Minecraft
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.client.sounds.SoundManager
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.cinema.scene.PlayingScene
import studio.sniffa.hideandseek.client.cinema.scene.SceneDirector
import studio.sniffa.hideandseek.client.cinema.scene.SceneEasing.smooth

object SceneScore {

    private val CHORDS = arrayOf(
        intArrayOf(-1, -1, 2, 6, 11),
        intArrayOf(-5, -5, -1, 2, 7),
        intArrayOf(2, -10, -6, -3, 2),
        intArrayOf(-3, -3, 1, 4, 9),
    )
    private val ARPEGGIO = intArrayOf(1, 3, 2, 4)
    private val RISER_SCALE = intArrayOf(-11, -10, -8, -6, -5, -3, -1, 1, 2, 4, 6, 7, 9, 11)
    private const val STEP_TICKS = 14L
    private const val SCORE_VOLUME = 0.42f
    private const val BASS_VOLUME = 0.55f
    private const val FLUTE_VOLUME = 0.14f
    private const val SCORE_FADE_SECONDS = 1.6
    private const val F_MINOR = -1
    private val ECHO_SECONDS = doubleArrayOf(0.42, 0.84, 1.3, 1.85)
    private val ECHO_VOLUMES = floatArrayOf(0.6f, 0.4f, 0.26f, 0.15f)
    private const val HEART_SLOW_NANOS = 900_000_000.0
    private const val HEART_FAST_NANOS = 330_000_000.0
    private const val PHONE_VOLUME = 0.6f
    private val PHONE_SOUND: SoundEvent = SoundEvent.createVariableRangeEvent(HideAndSeek.id("intro.phone"))
    private const val RISER_SILENCE = 0.88
    private const val TAPE_FROM = 0.55
    private const val TAPE_DROP = 0.45
    private const val RISER_SLOW_NANOS = 220_000_000.0
    private const val RISER_FAST_NANOS = 45_000_000.0

    fun ringPhone() {
        Minecraft.getInstance().soundManager.play(SimpleSoundInstance.forUI(PHONE_SOUND, 1f, PHONE_VOLUME))
    }

    fun tick() {
        val playing = SceneDirector.playing
        if (playing.isEmpty()) {
            return
        }
        val level = Minecraft.getInstance().level ?: return
        val sounds = Minecraft.getInstance().soundManager
        for ((entityId, scene) in playing) {
            if (level.getEntity(entityId) == null) {
                continue
            }
            if (scene.revealAt != 0L) {
                resolve(scene, sounds)
                continue
            }
            val rise = if (scene.riserAt == 0L) -1.0 else ((System.nanoTime() - scene.riserAt).toDouble() / scene.riserNanos).coerceIn(0.0, 1.0)
            if (rise >= 0.0) {
                riser(scene, rise, sounds)
            }
            if (rise >= RISER_SILENCE) {
                continue
            }
            if ((System.nanoTime() - scene.startedAt) / 1.0e9 < scene.clip.phoneGone) {
                continue
            }
            arpeggio(scene, rise, sounds)
        }
    }

    private fun resolve(scene: PlayingScene, sounds: SoundManager) {
        val after = (System.nanoTime() - scene.revealAt) / 1.0e9
        while (scene.echoes < ECHO_SECONDS.size && after >= ECHO_SECONDS[scene.echoes]) {
            val volume = ECHO_VOLUMES[scene.echoes]
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.5f, volume))
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), pitch(F_MINOR), volume))
            scene.echoes++
        }
        if (!scene.resolved) {
            scene.resolved = true
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.WARDEN_SONIC_BOOM, 0.5f, 0.35f))
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.5f, 1f))
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), pitch(F_MINOR), 0.9f))
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), pitch(F_MINOR + 7), 0.5f))
            for (tone in intArrayOf(F_MINOR, 2, 6)) {
                sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HARP.value(), pitch(tone), 0.4f))
            }
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.BEACON_ACTIVATE, 0.9f, 0.45f))
        }
    }

    private fun arpeggio(scene: PlayingScene, rise: Double, sounds: SoundManager) {
        val tape = if (rise < TAPE_FROM) 1.0 else 1.0 - TAPE_DROP * smooth((rise - TAPE_FROM) / (RISER_SILENCE - TAPE_FROM))
        val outro = if (rise <= 0.0) 1.0 else 1.0 - smooth((rise / (RISER_SILENCE - 0.08)).coerceIn(0.0, 1.0))
        val since = (System.nanoTime() - scene.startedAt) / 1.0e9 - scene.clip.phoneGone
        val fade = smooth((since / SCORE_FADE_SECONDS).coerceIn(0.0, 1.0)) * outro
        val ticks = (System.nanoTime() - scene.startedAt) / SceneDirector.TICK_NANOS
        if (ticks - scene.noteAt > 20) {
            scene.noteAt = ticks
        }
        while (ticks >= scene.noteAt) {
            val chord = CHORDS[(scene.note / ARPEGGIO.size) % CHORDS.size]
            val step = scene.note % ARPEGGIO.size
            val volume = (SCORE_VOLUME * fade * tape).toFloat()
            val bend = tape.toFloat()
            if (step == 0) {
                sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), pitch(chord[0]) * bend, (BASS_VOLUME * fade * tape).toFloat()))
                sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_FLUTE.value(), pitch(chord[3]) * bend, (FLUTE_VOLUME * fade * tape).toFloat()))
            }
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HARP.value(), pitch(chord[ARPEGGIO[step]]) * bend, volume))
            scene.note++
            scene.noteAt += Math.round(STEP_TICKS / tape)
        }
    }

    private fun riser(scene: PlayingScene, rise: Double, sounds: SoundManager) {
        if (rise >= RISER_SILENCE) {
            return
        }
        if (!scene.hummed && rise >= 0.2) {
            scene.hummed = true
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.BEACON_AMBIENT, 0.5f, 0.9f))
        }
        val now = System.nanoTime()
        val beat = (HEART_SLOW_NANOS + (HEART_FAST_NANOS - HEART_SLOW_NANOS) * rise).toLong()
        if (now - scene.heartStep >= beat) {
            scene.heartStep = now
            val thump = (0.25 + 0.45 * rise).toFloat()
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.5f, thump))
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), pitch(F_MINOR), thump * 0.6f))
        }
        val gap = (RISER_SLOW_NANOS + (RISER_FAST_NANOS - RISER_SLOW_NANOS) * rise).toLong()
        if (now - scene.riserStep < gap) {
            return
        }
        scene.riserStep = now
        val tone = RISER_SCALE[(rise * (RISER_SCALE.size - 1)).toInt().coerceIn(0, RISER_SCALE.size - 1)]
        val volume = (0.1 + 0.32 * rise).toFloat()
        sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HARP.value(), pitch(tone), volume))
        if (rise > 0.6) {
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), pitch(tone), volume * 0.3f))
        }
    }

    private fun pitch(semitone: Int): Float = Math.pow(2.0, semitone / 12.0).toFloat()
}
