package studio.sniffa.hideandseek.client.net

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.client.networking.v1.ServerboundPlayChannelEvents
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import org.slf4j.LoggerFactory
import studio.sniffa.hideandseek.HideAndSeek
import studio.sniffa.hideandseek.client.setup.ShaderGuard
import studio.sniffa.hideandseek.net.payload.session.HandshakePayload
import studio.sniffa.hideandseek.net.payload.session.ModsPayload
import studio.sniffa.hideandseek.net.payload.session.VersionPayload
import studio.sniffa.hideandseek.protocol.Protocol

object Handshake {

    private val LOGGER = LoggerFactory.getLogger("${HideAndSeek.MOD_ID}/handshake")

    @Volatile
    var state: State = State.DISCONNECTED
        private set

    enum class State {
        DISCONNECTED,

        SERVER_UNAWARE,

        REGISTERED,
    }

    val onEventServer: Boolean
        get() = state == State.REGISTERED

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(VersionPayload.TYPE) { _, _ -> }

        ClientPlayConnectionEvents.JOIN.register { _, _, _ ->
            state = State.SERVER_UNAWARE
            eventAddress = null
            sendIfPossible()
        }

        ClientPlayConnectionEvents.DISCONNECT.register { _, _ ->
            state = State.DISCONNECTED
        }

        ServerboundPlayChannelEvents.REGISTER.register { _, _, _, channels: List<net.minecraft.resources.Identifier> ->
            if (channels.contains(HandshakePayload.ID)) sendIfPossible()
        }
    }

    @Volatile
    var eventAddress: String? = null
        private set

    private fun loadedMods(): List<ModsPayload.Entry> =
        FabricLoader.getInstance().allMods
            .filter { it.containingMod.isEmpty && it.metadata.type != "builtin" }
            .map { ModsPayload.Entry(it.metadata.id.take(MOST_CHARS), it.metadata.name.take(MOST_CHARS)) }

    private const val MOST_CHARS = 80

    private fun sendIfPossible() {
        if (!ClientPlayNetworking.canSend(HandshakePayload.TYPE)) return

        ClientPlayNetworking.send(HandshakePayload(Protocol.VERSION, HideAndSeek.version))
        state = State.REGISTERED
        eventAddress = Minecraft.getInstance().currentServer?.ip ?: eventAddress
        if (ClientPlayNetworking.canSend(ModsPayload.TYPE)) {
            ClientPlayNetworking.send(ModsPayload(loadedMods()))
        }
        LOGGER.info("Announced as version {} (protocol {}).", HideAndSeek.version, Protocol.VERSION)
        ShaderGuard.onEventJoined()
        studio.sniffa.hideandseek.client.setup.PackGuard.onEventJoined()
    }
}
