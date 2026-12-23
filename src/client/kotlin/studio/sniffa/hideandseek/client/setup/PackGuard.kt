package studio.sniffa.hideandseek.client.setup

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import org.slf4j.LoggerFactory
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.setup.memory.GuardMemory

object PackGuard {

    private val LOGGER = LoggerFactory.getLogger("${HideAndSeek.MOD_ID}/packs")

    private const val OWN_PACK = "file/"
    private const val CHECK_EVERY_TICKS = 100

    @Volatile
    private var before: List<String>? = null

    @Volatile
    private var guarding = false

    @Volatile
    private var told = false

    private val memory = GuardMemory("packs")

    private var applied: List<String>? = null

    private var switches = 0

    private const val MOST_SWITCHES = 3

    private var ticks = 0

    fun install() {
        ClientLifecycleEvents.CLIENT_STARTED.register {
            before = memory.left()
            leave(reload = true)
        }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client -> client.execute { leave(reload = true) } }
        ClientLifecycleEvents.CLIENT_STOPPING.register { leave(reload = false) }
        ClientTickEvents.END_CLIENT_TICK.register { recheck() }
    }

    fun onEventJoined() {
        if (guarding) return
        guarding = true
        Minecraft.getInstance().execute { switchOff() }
    }

    private fun recheck() {
        if (!guarding || ++ticks < CHECK_EVERY_TICKS) return
        ticks = 0
        val selected = Minecraft.getInstance().resourcePackRepository.selectedIds.toList()
        if (selected == applied) return
        switchOff()
    }

    private fun switchOff() {
        val client = Minecraft.getInstance()
        val repository = client.resourcePackRepository
        val selected = repository.selectedIds.toList()
        val own = selected.filter { it.startsWith(OWN_PACK) }
        if (own.isEmpty()) {
            applied = selected
            return
        }
        if (switches >= MOST_SWITCHES) {
            applied = selected
            LOGGER.warn("Resource packs keep coming back; not reloading again this session.")
            return
        }
        switches++
        if (before == null) {
            before = selected
            memory.keep(selected)
        }
        repository.setSelected(selected - own.toSet())
        client.options.updateResourcePacks(repository)
        applied = repository.selectedIds.toList()
        LOGGER.info("Turned off {} resource pack(s) for the event.", own.size)
        if (!told) {
            told = true
            client.player?.sendSystemMessage(Component.literal("Eigene Texturenpakete sind während des Events aus. Danach gehen sie wieder an.")
                .withStyle(ChatFormatting.YELLOW))
        }
    }

    private fun leave(reload: Boolean) {
        guarding = false
        told = false
        applied = null
        switches = 0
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
        memory.forget()
        LOGGER.info("Turned the player's resource packs back on.")
    }
}
