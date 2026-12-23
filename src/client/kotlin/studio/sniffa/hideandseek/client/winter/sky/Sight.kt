package studio.sniffa.hideandseek.client.winter.sky

import net.minecraft.client.Minecraft
import net.minecraft.world.effect.MobEffects

object Sight {

    private const val FADE_TICKS = 20f

    fun clear(): Float {
        val blind = Minecraft.getInstance().player?.getEffect(MobEffects.BLINDNESS) ?: return 1f
        return left(blind.isInfiniteDuration, blind.duration)
    }

    fun left(endless: Boolean, ticks: Int): Float =
        if (endless) 0f else (1f - ticks / FADE_TICKS).coerceIn(0f, 1f)
}
