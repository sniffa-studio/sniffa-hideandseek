package studio.sniffa.hideandseek.client.ui.admin.voice

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import studio.sniffa.hideandseek.net.payload.admin.VoiceStatePayload

object VoiceState {

    @Volatile
    var latest: VoiceStatePayload? = null
        private set

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(VoiceStatePayload.TYPE) { payload, _ -> latest = payload }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client -> client.execute { latest = null } }
    }
}
