package studio.sniffa.hideandseek.client.winter.drink

import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import studio.sniffa.hideandseek.client.setup.Switches

object SwappedKeys {

    private const val AFTER_MILLIS = 3000L

    @Volatile
    private var until = 0L

    fun holdUntil(endsAt: Long) {
        until = maxOf(until, endsAt + AFTER_MILLIS)
    }

    fun clear() {
        until = 0L
    }

    fun partner(key: KeyMapping): KeyMapping? {
        if (System.currentTimeMillis() >= until || !Switches.on(Switches.SWAPPED_KEYS)) return null
        val options = Minecraft.getInstance().options
        return when {
            key === options.keyUp -> options.keyDown
            key === options.keyDown -> options.keyUp
            key === options.keyLeft -> options.keyRight
            key === options.keyRight -> options.keyLeft
            key === options.keyAttack -> options.keyUse
            key === options.keyUse -> options.keyAttack
            else -> null
        }
    }
}
