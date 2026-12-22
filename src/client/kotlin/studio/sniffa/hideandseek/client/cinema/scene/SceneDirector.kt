package studio.sniffa.hideandseek.client.cinema.scene

import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.world.entity.LivingEntity
import studio.sniffa.hideandseek.client.cinema.Cinema
import studio.sniffa.hideandseek.client.cinema.PedestalFrames
import studio.sniffa.hideandseek.client.cinema.scene.pose.SceneClip
import studio.sniffa.hideandseek.client.cinema.scene.pose.SceneClips
import studio.sniffa.hideandseek.client.cinema.scene.score.SceneScore
import studio.sniffa.hideandseek.net.payload.cinema.ScenePayload

object SceneDirector {

    const val TICK_NANOS = 50_000_000L
    const val REVEAL_MILLIS = 6500L
    private const val CLOSING_MILLIS = 400f
    private const val TICK_SECONDS = 0.05f
    private const val FIGURE_LOAD_NANOS = 40_000_000_000L

    val playing = HashMap<Int, PlayingScene>()

    fun start(payload: ScenePayload) {
        if (payload.scene.startsWith("reveal:")) {
            reveal(payload)
            return
        }
        if (payload.scene.startsWith("riser:")) {
            val scene = playing[payload.entityId] ?: return
            val ticks = payload.scene.removePrefix("riser:").toLongOrNull() ?: return
            scene.riserAt = System.nanoTime()
            scene.riserNanos = ticks.coerceAtLeast(10L) * TICK_NANOS
            return
        }
        if (payload.scene.startsWith("hold:")) {
            hold(payload)
            return
        }
        val clip = SceneClips.named(payload.scene) ?: return
        playing[payload.entityId] = PlayingScene(clip, System.nanoTime() - payload.elapsedTicks * TICK_NANOS, payload.cameraStart)
        Cinema.sceneBars()
        if (clip.phoneGone < Float.MAX_VALUE && payload.elapsedTicks * TICK_SECONDS < clip.phoneGone) {
            SceneScore.ringPhone()
        }
    }

    private fun reveal(payload: ScenePayload) {
        val scene = playing[payload.entityId] ?: return
        val figure = Minecraft.getInstance().level?.getEntity(payload.entityId) as? LivingEntity ?: return
        scene.revealAt = System.nanoTime()
        scene.revealFrom = payload.cameraStart
        scene.revealClip = SceneClips.named("seeker_reveal")
        scene.reach = Double.NaN
        Cinema.sceneReveal(figure.position(), figure.yBodyRot, payload.scene.removePrefix("reveal:"), REVEAL_MILLIS)
    }

    private fun hold(payload: ScenePayload) {
        val seconds = payload.scene.removePrefix("hold:").toLongOrNull() ?: return
        val seeker = Minecraft.getInstance().level?.getEntity(payload.entityId) ?: return
        PedestalFrames.begin(listOf(PedestalFrames.Frame(seeker.position(), PedestalFrames.SEEKER_RED, 0L)), seconds * 1000L)
    }

    fun forgetVanished(level: ClientLevel) {
        playing.keys.removeIf { level.getEntity(it) == null && System.nanoTime() - playing[it]!!.startedAt > FIGURE_LOAD_NANOS }
    }

    fun filming(level: ClientLevel): Boolean =
        playing.entries.any { level.getEntity(it.key) != null && !revealDone(it.value) }

    fun revealDone(scene: PlayingScene): Boolean =
        scene.revealAt != 0L && System.nanoTime() - scene.revealAt > REVEAL_MILLIS * 1_000_000L

    fun closing(): Float {
        val scene = playing.values.firstOrNull { it.revealAt != 0L && !revealDone(it) } ?: return 0f
        val left = REVEAL_MILLIS - (System.nanoTime() - scene.revealAt) / 1_000_000L
        return (1f - left / CLOSING_MILLIS).coerceIn(0f, 1f)
    }

    fun seconds(entityId: Int): Pair<SceneClip, Float>? {
        val scene = playing[entityId] ?: return null
        val time = (System.nanoTime() - scene.startedAt) / 1.0e9f
        if (time > scene.clip.length) {
            return null
        }
        return scene.clip to time.coerceAtLeast(0f)
    }

    fun posing(entityId: Int): Pair<SceneClip, Float>? {
        val scene = playing[entityId] ?: return null
        val reveal = scene.revealClip
        if (scene.revealAt != 0L && reveal != null) {
            val time = ((System.nanoTime() - scene.revealAt) / 1.0e9f).coerceIn(0f, reveal.length)
            return reveal to time
        }
        return seconds(entityId)
    }
}
