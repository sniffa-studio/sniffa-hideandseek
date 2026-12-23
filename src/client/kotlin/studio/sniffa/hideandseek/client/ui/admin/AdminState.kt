package studio.sniffa.hideandseek.client.ui.admin

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import studio.sniffa.hideandseek.net.payload.admin.AdminStatePayload

object AdminState {

    @Volatile
    var latest: AdminStatePayload? = null
        private set

    fun install() {
        ClientPlayNetworking.registerGlobalReceiver(AdminStatePayload.TYPE) { payload, _ -> latest = payload }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client -> client.execute { latest = null } }
    }
}
