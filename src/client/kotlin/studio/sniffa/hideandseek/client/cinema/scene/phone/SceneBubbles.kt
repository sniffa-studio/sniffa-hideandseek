package studio.sniffa.hideandseek.client.cinema.scene.phone

import net.minecraft.client.Minecraft
import net.minecraft.world.entity.LivingEntity
import studio.sniffa.hideandseek.client.cinema.scene.SceneDirector

class Bubble(val x: Double, val y: Double, val z: Double, val yaw: Float, val shown: Float, val fade: Float)

object SceneBubbles {

    private const val BUBBLE_FROM = 1.2f
    private const val BUBBLE_GONE_BEFORE = 0.4f
    private const val BUBBLE_FADE_SECONDS = 0.35f
    private const val BUBBLE_FADE_IN_SECONDS = 0.12f

    fun visible(): List<Bubble> {
        val playing = SceneDirector.playing
        if (playing.isEmpty()) return emptyList()
        val client = Minecraft.getInstance()
        val level = client.level ?: return emptyList()
        val partial = client.deltaTracker.getGameTimeDeltaPartialTick(false)
        val now = System.nanoTime()
        val found = ArrayList<Bubble>()
        for ((entityId, scene) in playing) {
            val phoneGone = scene.clip.phoneGone
            if (phoneGone == Float.MAX_VALUE) continue
            val time = ((now - scene.startedAt) / 1.0e9).toFloat()
            val shown = time - BUBBLE_FROM
            val until = phoneGone - BUBBLE_GONE_BEFORE
            if (shown <= 0f || time >= until) continue
            val figure = level.getEntity(entityId) as? LivingEntity ?: continue
            val eyes = figure.getEyePosition(partial)
            val fade = minOf(1f, (until - time) / BUBBLE_FADE_SECONDS, shown / BUBBLE_FADE_IN_SECONDS)
            found.add(Bubble(eyes.x, eyes.y, eyes.z, figure.yBodyRot, shown, fade.coerceIn(0f, 1f)))
        }
        return found
    }
}
