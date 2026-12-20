package studio.sniffa.hideandseek.client.cinema

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.phys.Vec3
import org.joml.Vector3f
import studio.sniffa.hideandseek.client.cinema.stage.StageFireworks
import studio.sniffa.hideandseek.client.cinema.stage.StageShow
import studio.sniffa.hideandseek.client.cinema.stage.StageShow.Companion.DRUM_MILLIS
import studio.sniffa.hideandseek.client.cinema.stage.StageSpotlights
import studio.sniffa.hideandseek.client.prop.Props
import studio.sniffa.hideandseek.prop.PropKind

object Stage {

    private const val DRUM_SLOWEST = 190L
    private const val DRUM_FASTEST = 45L
    private const val BURST_SECONDS = 0.5
    private const val GIFT_ABOVE = 0.0

    @Volatile
    private var show: StageShow? = null

    fun install() {
        ClientTickEvents.END_CLIENT_TICK.register { tick() }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client -> client.execute { stop() } }
        LevelRenderEvents.END_MAIN.register(LevelRenderEvents.EndMain { show?.let { StageSpotlights.draw(it) } })
    }

    fun begin(
        spots: List<Vec3>, yaws: List<Float>, reveals: LongArray, length: Long, centre: Vec3, facing: Vec3, finale: Long,
        gifts: Boolean = true, tint: Vector3f? = null, brightness: Float = 1f, sweep: Boolean = true, confetti: Boolean = true,
    ) {
        stop()
        val side = Vec3(-facing.z, 0.0, facing.x)
        val starting = StageShow(System.currentTimeMillis(), length, spots, reveals, centre, facing, side, tint, brightness, sweep, confetti)
        if (finale >= 0L) StageFireworks.planFinale(starting, spots[0], finale)
        show = starting
        if (gifts) spots.forEachIndexed { place, spot ->
            Props.place(PropKind.GIFT, spot.x, spot.y + GIFT_ABOVE, spot.z, yaws[place], reveals[place] / 1000.0 + BURST_SECONDS)
        }
    }

    fun stop() {
        show = null
        Props.clear(PropKind.GIFT)
        StageSpotlights.close()
    }

    private fun tick() {
        val current = show ?: return
        val now = System.currentTimeMillis() - current.startedAt
        if (now > current.length) {
            stop()
            return
        }
        for (place in current.spots.indices) {
            val reveal = current.reveals[place]
            if (now in (reveal - DRUM_MILLIS) until reveal && now >= current.drumAt) {
                val left = (reveal - now) / DRUM_MILLIS.toFloat()
                current.drumAt = now + (DRUM_FASTEST + (DRUM_SLOWEST - DRUM_FASTEST) * left * left).toLong()
                play(SoundEvents.NOTE_BLOCK_SNARE.value(), 1f + (1f - left) * 0.25f, 0.55f + (1f - left) * 0.35f)
            }
            if (now >= reveal && !current.burst[place]) {
                current.burst[place] = true
                if (current.confetti) {
                    play(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.7f, 1f)
                    play(SoundEvents.FIREWORK_ROCKET_BLAST, 1.1f, 0.8f)
                    StageFireworks.confetti(current.spots[place])
                }
            }
        }
        StageFireworks.fire(current, now)
    }

    private fun play(sound: SoundEvent, pitch: Float, volume: Float) {
        Minecraft.getInstance().soundManager.play(SimpleSoundInstance.forUI(sound, pitch, volume))
    }
}
