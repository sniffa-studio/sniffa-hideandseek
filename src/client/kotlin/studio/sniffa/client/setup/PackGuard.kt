package studio.sniffa.client.setup

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import org.slf4j.LoggerFactory
import studio.sniffa.Hideandseek

object PackGuard {

    private val LOGGER = LoggerFactory.getLogger("${Hideandseek.MOD_ID}/packs")

    private const val OWN_PACK = "file/"
    private const val CHECK_EVERY_TICKS = 100

    @Volatile
    private var before: List<String>? = null

    @Volatile
    private var guarding = false

    private var ticks = 0

    fun install() {
        ClientPlayConnectionEvents.DISCONNECT.register { _, client -> client.execute { leave(reload = true) } }
        ClientLifecycleEvents.CLIENT_STOPPING.register { leave(reload = false) }
        ClientTickEvents.END_CLIENT_TICK.register { recheck() }
    }

    fun onEventJoined() {
        guarding = true
        Minecraft.getInstance().execute { switchOff("Eigene Texturenpakete sind während des Events aus. Danach gehen sie wieder an.") }
    }

    private fun recheck() {
        if (!guarding || ++ticks < CHECK_EVERY_TICKS) return
        ticks = 0
        switchOff("Eigene Texturenpakete bleiben während des Events aus.")
    }

    private fun switchOff(message: String) {
        val client = Minecraft.getInstance()
        val repository = client.resourcePackRepository
        val selected = repository.selectedIds.toList()
        val own = selected.filter { it.startsWith(OWN_PACK) }
        if (own.isEmpty()) return
        if (before == null) before = selected
        repository.setSelected(selected - own.toSet())
        client.options.updateResourcePacks(repository)
        LOGGER.info("Turned off {} resource pack(s) for the event.", own.size)
        client.player?.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.YELLOW))
    }

    private fun leave(reload: Boolean) {
        guarding = false
        ticks = 0
        val packs = before ?: return
        before = null
        val client = Minecraft.getInstance()
        val repository = client.resourcePackRepository
        val available = repository.availableIds.toSet()
        repository.setSelected(packs.filter { it in available })
        if (reload) {
            client.options.updateResourcePacks(repository)
        } else {
            client.options.resourcePacks.clear()
            client.options.resourcePacks.addAll(repository.selectedIds)
            client.options.save()
        }
        LOGGER.info("Turned the player's resource packs back on.")
    }
}
