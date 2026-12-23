package studio.sniffa.hideandseek.client.cinema.scene.tears

import net.minecraft.client.Minecraft
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.sounds.SoundEvents
import studio.sniffa.hideandseek.client.cinema.scene.SceneDirector

class Tears(val streak: Float, val dropSide: Int, val drop: Float)

object SceneTears {

    const val TEARS_FROM = 1.5f
    const val TEARS_UNTIL_BEFORE_PHONE = 0.3f
    private const val SNIFF_EVERY_TICKS = 52L
    private const val STREAK_GROW_SECONDS = 1.8f
    private const val DROP_EVERY_SECONDS = 1.3f
    private const val DROP_FALL_SECONDS = 0.55f

    fun sniffle() {
        val playing = SceneDirector.playing
        if (playing.isEmpty()) return
        val client = Minecraft.getInstance()
        val level = client.level ?: return
        if (client.isPaused) return
        for ((entityId, scene) in playing) {
            val phoneGone = scene.clip.phoneGone
            if (phoneGone == Float.MAX_VALUE) continue
            val time = ((System.nanoTime() - scene.startedAt) / 1.0e9).toFloat()
            if (time < TEARS_FROM || time > phoneGone - TEARS_UNTIL_BEFORE_PHONE) continue
            if (level.getEntity(entityId) == null) continue
            val tick = level.gameTime
            if (tick % SNIFF_EVERY_TICKS == 0L) {
                client.soundManager.play(SimpleSoundInstance.forUI(SoundEvents.FOX_SNIFF, 1.25f, 0.3f))
            }
        }
    }

    fun of(entityId: Int): Tears? {
        val scene = SceneDirector.playing[entityId] ?: return null
        if (scene.revealAt != 0L) return null
        val phoneGone = scene.clip.phoneGone
        if (phoneGone == Float.MAX_VALUE) return null
        val time = ((System.nanoTime() - scene.startedAt) / 1.0e9).toFloat()
        val until = phoneGone - TEARS_UNTIL_BEFORE_PHONE
        if (time < TEARS_FROM || time > until) return null
        val crying = time - TEARS_FROM
        val streak = (crying / STREAK_GROW_SECONDS).coerceIn(0f, 1f)
        val cycle = crying / DROP_EVERY_SECONDS
        val side = if (cycle.toInt() % 2 == 0) 1 else -1
        val fall = ((cycle - cycle.toInt()) * DROP_EVERY_SECONDS / DROP_FALL_SECONDS)
        val drop = if (streak >= 1f && fall < 1f) fall else -1f
        return Tears(streak, side, drop)
    }
}
